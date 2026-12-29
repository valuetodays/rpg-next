package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition.ItemCondition;
import com.valuetodays.rpgnext.core.event.EventDefinition.HeroEquipmentCondition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.event.EventDefinition.PartyMemberCondition;
import com.valuetodays.rpgnext.core.event.EventDefinition.ItemChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.ExperienceGain;
import com.valuetodays.rpgnext.core.event.EventDefinition.Recovery;
import com.valuetodays.rpgnext.core.event.EventDefinition.AttributeGain;
import com.valuetodays.rpgnext.core.event.EventDefinition.LearnSkill;
import com.valuetodays.rpgnext.core.event.EventDefinition.ResourceTransaction;
import com.valuetodays.rpgnext.core.event.EventDefinition.SetMapLeader;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Goods;
import com.valuetodays.rpgnext.core.event.EventDefinition.FlagCondition;
import com.valuetodays.rpgnext.core.event.EventDefinition.SetFlag;
import com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle;
import com.valuetodays.rpgnext.core.event.EventDefinition.PositionTrigger;
import com.valuetodays.rpgnext.core.event.EventDefinition.RegionInteraction;
import com.valuetodays.rpgnext.core.event.EventDefinition.ActorInRegion;
import com.valuetodays.rpgnext.core.event.EventDefinition.Transition;
import com.valuetodays.rpgnext.core.event.EventDefinition.Repeat;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;

/** Static content bundle; display names are separate from stable logical IDs. */
public record ContentPack(String title, String playerName, String initialMap,
                          EventCatalog catalog, Map<String, MapView> views, List<Objective> objectives, BattleContent battle, InventoryContent inventory, Ending ending) {
    public record Ending(String flag, String title, String text) {
        public Ending {
            requireText(flag);
            requireText(title);
            requireText(text);
        }
    }

    /** First matching objective wins; null map means every map. */
    public record Objective(String mapId, List<FlagCondition> conditions, String text) {
        public Objective {
            conditions = List.copyOf(conditions);
            requireText(text);
            if (mapId != null) {
                requireText(mapId);
            }
        }

        public boolean matches(String currentMap, Map<String, Boolean> flags) {
            return (mapId == null || mapId.equals(currentMap))
                && conditions.stream().allMatch(c -> flags.getOrDefault(c.flagId(), false) == c.expected());
        }

        boolean fallback() {
            return mapId == null && conditions.isEmpty();
        }
    }

    public record MapView(String name, Map<String, String> npcNames) {
        public MapView {
            requireText(name);
            npcNames = Map.copyOf(npcNames);
            npcNames.values().forEach(ContentPack::requireText);
        }
    }

    public ContentPack {
        requireText(title);
        requireText(playerName);
        requireText(initialMap);
        Objects.requireNonNull(catalog);
        Objects.requireNonNull(battle);
        Objects.requireNonNull(inventory);
        Objects.requireNonNull(ending);
        var characterIds = new HashSet<String>();
        characterIds.add(battle.heroGrowth().id());
        battle.companions().forEach(c -> characterIds.add(c.growth().id()));
        for (var item : inventory.items().values()) {
            if (item instanceof com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment gear
                && !characterIds.containsAll(gear.allowedCharacters())) {
                throw new IllegalArgumentException("Unknown equipment character restriction: " + gear.id());
            }
        }
        validateResourceReferences(catalog, battle, inventory);
        catalog.map(initialMap);
        views = Map.copyOf(views);
        objectives = List.copyOf(objectives);
        if (objectives.isEmpty() || !objectives.getLast().fallback()) {
            throw new IllegalArgumentException("Objectives require a final unconditional fallback");
        }
        var reserved = catalog.obstacleFlags();
        if (reserved.contains(ending.flag())
            || battle.companions().stream().anyMatch(c -> reserved.contains(c.membershipFlag()))) {
            throw new IllegalArgumentException("Obstacle flag cannot control party membership or ending");
        }
        var flags = new HashSet<>(reserved);
        for (var map : catalog.maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (action instanceof StartBattle start) {
                        battle.encounter(start.encounterId());
                        if (event.repeat() == Repeat.REPEATABLE || event.triggers().size() != 1
                            || !(event.triggers().getFirst() instanceof PositionTrigger trigger)
                            || trigger.transition() != Transition.ENTER
                            || !event.conditions().contains(new ActorInRegion(trigger.regionId()))
                            || map.regions().get(trigger.regionId()).tiles().stream().anyMatch(t ->
                                !map.collision().isWalkable(t) || map.npcSpawns().containsValue(t))) {
                            throw new IllegalArgumentException("Encounter must use a walkable, guarded ENTER region: " + event.id());
                        }
                    }
                    if (action instanceof com.valuetodays.rpgnext.core.event.EventDefinition.OpenShop shop) {
                        inventory.shop(shop.shopId());
                    }
                    if (action instanceof com.valuetodays.rpgnext.core.event.EventDefinition.GrantLoot loot) {
                        loot.items().keySet().forEach(inventory::item);
                    }
                    flags.addAll(com.valuetodays.rpgnext.core.event.EventDefinition.writtenFlags(action));
                }
            }
        }
        for (var map : catalog.maps().values()) {
            for (var event : map.events()) {
                event.validateOptionConditions(c -> {
                    if (c instanceof FlagCondition f && !flags.contains(f.flagId())) {
                        throw new IllegalArgumentException("Unknown option flag: " + f.flagId());
                    }
                });
            }
        }
        if (!flags.contains(ending.flag())) {
            throw new IllegalArgumentException("Unknown ending flag: " + ending.flag());
        }
        for (int i = 0; i < objectives.size(); i++) {
            var objective = objectives.get(i);
            if (i < objectives.size() - 1 && objective.fallback()) {
                throw new IllegalArgumentException("Unconditional objective must be last");
            }
            if (objective.mapId() != null) {
                catalog.map(objective.mapId());
            }
            var seen = new HashSet<String>();
            for (var condition : objective.conditions()) {
                if (!flags.contains(condition.flagId()) || !seen.add(condition.flagId())) {
                    throw new IllegalArgumentException("Unknown or repeated objective flag: " + condition.flagId());
                }
            }
        }
        if (!views.keySet().equals(catalog.maps().keySet())) {
            throw new IllegalArgumentException("Map presentation keys differ from catalog");
        }
        for (var entry : views.entrySet()) {
            if (!entry.getValue().npcNames().keySet().equals(catalog.map(entry.getKey()).npcSpawns().keySet())) {
                throw new IllegalArgumentException("NPC presentation keys differ: " + entry.getKey());
            }
        }
    }

    /** Chapter-only companions must not require edits to the legacy base scenario. */
    public void validateMembershipReferences(EventCatalog... catalogs) {
        var flags = new HashSet<String>();
        for (var catalog : catalogs) {
            for (var map : catalog.maps().values()) {
                for (var event : map.events()) {
                    for (var action : event.actions()) {
                        flags.addAll(com.valuetodays.rpgnext.core.event.EventDefinition.writtenFlags(action));
                    }
                }
            }
        }
        for (var companion : battle.companions()) {
            if (!flags.contains(companion.membershipFlag())) {
                throw new IllegalArgumentException("Unknown membership flag: " + companion.membershipFlag());
            }
        }
    }

    static void validateResourceReferences(EventCatalog catalog, BattleContent battle, InventoryContent inventory) {
        validateResourceReferences(catalog, battle, inventory, StoryJournal.empty());
    }

    static void validateResourceReferences(EventCatalog catalog, BattleContent battle, InventoryContent inventory,
                                           StoryJournal journal) {
        var tasks = journal.tasks().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
            StoryJournal.Task::id, task -> task));
        var targets = new HashSet<String>();
        targets.add(battle.heroGrowth().id());
        battle.companions().forEach(c -> targets.add(c.growth().id()));
        for (var map : catalog.maps().values()) {
            for (var event : map.events()) {
                java.util.function.Consumer<com.valuetodays.rpgnext.core.event.EventDefinition.Condition> check = condition -> {
                    if (condition instanceof com.valuetodays.rpgnext.core.event.StoryStateCondition state) {
                        state.validateReferences(targets, tasks, battle.skills().keySet());
                    }
                    if (condition instanceof HeroEquipmentCondition gear && !(inventory.item(gear.itemId()) instanceof Equipment)) {
                        throw new IllegalArgumentException(map.id() + "/" + event.id() + " expected equipment: " + gear.itemId());
                    }
                    if (condition instanceof ItemCondition item) {
                        validateOrdinaryItem(inventory, item.itemId());
                    }
                    if (condition instanceof PartyMemberCondition member && !targets.contains(member.characterId())) {
                        throw new IllegalArgumentException("Unknown party condition character: " + member.characterId());
                    }
                };
                event.validateConditions(check);
                event.validateOptionConditions(check);
                for (var action : event.actions()) {
                    if (action instanceof StartBattle start && !start.excluded().isEmpty()) {
                        if (!targets.containsAll(start.excluded())
                            || start.excluded().contains(battle.heroGrowth().id())) {
                            throw new IllegalArgumentException("Battle exclusion requires known companion IDs: " + event.id());
                        }
                        // Reject before any authored action can commit side effects.
                        if (event.actions().getFirst() != action
                            || event.eligibility() != com.valuetodays.rpgnext.core.event.EventDefinition.Eligibility.PLAYER
                            || event.triggers().size() != 1
                            || !(event.triggers().getFirst() instanceof RegionInteraction
                                || event.triggers().getFirst() instanceof PositionTrigger trigger
                                    && trigger.transition() == Transition.ENTER)) {
                            throw new IllegalArgumentException("Restricted encounter requires a fresh player ENTER or REGION starting with BATTLE: " + event.id());
                        }
                    }
                    if (action instanceof StartBattle start && battle.encounter(start.encounterId()).escapeChance() > 0
                        && (event.actions().getFirst() != action
                            || event.triggers().size() != 1
                            || !(event.triggers().getFirst() instanceof PositionTrigger trigger)
                            || trigger.transition() != Transition.ENTER)) {
                        throw new IllegalArgumentException("Escapable encounter requires a fresh ENTER event starting with BATTLE: " + event.id());
                    }
                    if (action instanceof ItemChange item) {
                        validateOrdinaryItem(inventory, item.itemId());
                    }
                    if (action instanceof SetMapLeader leader && !targets.contains(leader.target())) {
                        throw new IllegalArgumentException("Unknown map leader character: " + leader.target());
                    }
                    if (action instanceof ResourceTransaction transaction) {
                        for (var operation : transaction.spec().operations()) {
                            var failure = ResourceTransactionPreparation.referenceFailure(operation, inventory, battle);
                            if (failure != null) {
                                throw new IllegalArgumentException(map.id() + "/" + event.id()
                                    + " invalid resource transaction operand: " + failure + " " + operation);
                            }
                        }
                    }
                    if (action instanceof LearnSkill learn) {
                        battle.skill(learn.skillId());
                    }
                    String target = switch (action) {
                        case ExperienceGain xp -> xp.target();
                        case Recovery recovery -> recovery.target();
                        case AttributeGain gain -> gain.target();
                        case LearnSkill learn -> learn.target();
                        default -> null;
                    };
                    if (target != null && !target.equals("PARTY") && !targets.contains(target)) {
                        throw new IllegalArgumentException("Unknown character resource target: " + target);
                    }
                }
            }
        }
    }

    private static void validateOrdinaryItem(InventoryContent inventory, String id) {
        if (inventory.item(id) instanceof Goods goods && goods.quest()) {
            throw new IllegalArgumentException("Story item is not an ordinary resource: " + id);
        }
    }

    public String objective(String mapId, Map<String, Boolean> flags) {
        catalog.map(mapId);
        return objectives.stream().filter(o -> o.matches(mapId, flags))
            .findFirst().orElseThrow().text();
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing content text");
        }
    }
}
