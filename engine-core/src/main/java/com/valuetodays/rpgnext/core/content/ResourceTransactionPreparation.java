package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.EventDefinition.ItemChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.LearnSkill;
import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.ResourceChange;
import com.valuetodays.rpgnext.core.event.ResourceTransactionSpec;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Goods;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Pure resource preparation. The caller owns guard, session publication and feedback. */
final class ResourceTransactionPreparation {
    private ResourceTransactionPreparation() {}

    record State(long silver, Inventory bag, Map<String, CharacterState> characters, Set<String> activeParty) {
        State {
            Objects.requireNonNull(bag);
            characters = Map.copyOf(characters);
            activeParty = Set.copyOf(activeParty);
            if (silver < 0 || !characters.keySet().containsAll(activeParty)
                || characters.entrySet().stream().anyMatch(e -> !e.getKey().equals(e.getValue().growth().id()))) {
                throw new IllegalArgumentException("Invalid resource transaction state");
            }
        }
    }

    enum Reason {
        UNKNOWN_ITEM, QUEST_ITEM, UNKNOWN_CHARACTER, UNKNOWN_SKILL,
        INSUFFICIENT_MONEY, INSUFFICIENT_ITEM, MONEY_OVERFLOW, ITEM_CAPACITY,
        INACTIVE_CHARACTER, SKILL_ALREADY_KNOWN, SKILL_LIMIT_OR_CONFLICT
    }

    sealed interface Result permits Prepared, Rejected {}

    /** Only changed character entries are returned; the caller merges them after successful preparation. */
    record Prepared(long silver, Inventory bag, Map<String, CharacterState> changedCharacters) implements Result {
        Prepared {
            changedCharacters = Map.copyOf(changedCharacters);
        }
    }

    /** No partially prepared state is exposed on failure. */
    record Rejected(Reason reason, ResourceChange operation) implements Result {}

    static Result prepare(ResourceTransactionSpec spec, State state, InventoryContent inventory, BattleContent battle) {
        Objects.requireNonNull(spec);
        Objects.requireNonNull(state);
        Objects.requireNonNull(inventory);
        Objects.requireNonNull(battle);
        // Validate all references first, independent of available balance or progress.
        for (var operation : spec.operations()) {
            var reason = referenceFailure(operation, inventory, battle);
            if (reason != null) {
                return new Rejected(reason, operation);
            }
        }
        long silver = state.silver();
        Inventory bag = state.bag();
        // Fees are always checked against the incoming state, before any rewards.
        for (var operation : spec.operations()) {
            if (operation instanceof MoneyChange money && !money.gain()) {
                if (silver < money.amount()) {
                    return new Rejected(Reason.INSUFFICIENT_MONEY, operation);
                }
                silver -= money.amount();
            } else if (operation instanceof ItemChange item && !item.gain()) {
                if (bag.count(item.itemId()) < item.quantity()) {
                    return new Rejected(Reason.INSUFFICIENT_ITEM, operation);
                }
                bag = bag.remove(item.itemId(), item.quantity());
            }
        }
        // A deduction may free a bag slot. Equipment, including departed characters, still counts.
        for (var operation : spec.operations()) {
            if (operation instanceof MoneyChange money && money.gain()) {
                try {
                    silver = Math.addExact(silver, money.amount());
                } catch (ArithmeticException overflow) {
                    return new Rejected(Reason.MONEY_OVERFLOW, operation);
                }
            } else if (operation instanceof ItemChange item && item.gain()) {
                long equipped = state.characters().values().stream()
                    .flatMap(member -> member.equipment().values().stream())
                    .filter(gear -> gear.id().equals(item.itemId())).count();
                if (item.quantity() > Inventory.LIMIT - bag.count(item.itemId()) - equipped) {
                    return new Rejected(Reason.ITEM_CAPACITY, operation);
                }
                try {
                    bag = bag.add(item.itemId(), item.quantity());
                } catch (IllegalArgumentException full) {
                    return new Rejected(Reason.ITEM_CAPACITY, operation);
                }
            }
        }
        var changed = new LinkedHashMap<String, CharacterState>();
        for (var operation : spec.operations()) {
            if (operation instanceof LearnSkill learn) {
                if (!state.activeParty().contains(learn.target())) {
                    return new Rejected(Reason.INACTIVE_CHARACTER, operation);
                }
                var member = changed.getOrDefault(learn.target(), state.characters().get(learn.target()));
                var skill = battle.skill(learn.skillId());
                if (member.hasSkill(skill.id())) {
                    return new Rejected(Reason.SKILL_ALREADY_KNOWN, operation);
                }
                try {
                    changed.put(learn.target(), member.learnSkill(skill));
                } catch (IllegalArgumentException rejected) {
                    return new Rejected(Reason.SKILL_LIMIT_OR_CONFLICT, operation);
                }
            }
        }
        return new Prepared(silver, bag, changed);
    }

    /** Also usable by the subsequent external-content validation, without a live session. */
    static Reason referenceFailure(ResourceChange operation, InventoryContent inventory, BattleContent battle) {
        if (operation instanceof ItemChange item) {
            var definition = inventory.items().get(item.itemId());
            if (definition == null) {
                return Reason.UNKNOWN_ITEM;
            }
            if (definition instanceof Goods goods && goods.quest()) {
                return Reason.QUEST_ITEM;
            }
        } else if (operation instanceof LearnSkill learn) {
            if (!battle.heroGrowth().id().equals(learn.target())
                && battle.companions().stream().noneMatch(c -> c.growth().id().equals(learn.target()))) {
                return Reason.UNKNOWN_CHARACTER;
            }
            if (!battle.skills().containsKey(learn.skillId())) {
                return Reason.UNKNOWN_SKILL;
            }
        }
        return null;
    }
}
