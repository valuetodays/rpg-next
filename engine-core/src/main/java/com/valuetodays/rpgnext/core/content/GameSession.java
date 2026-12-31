package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.event.StoryStateCondition;
import com.valuetodays.rpgnext.core.event.InteractionTargets;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.SceneActorIdentities;
import com.valuetodays.rpgnext.core.event.ShopInteractionMarkers;
import com.valuetodays.rpgnext.core.event.TaskInteractionMarkers;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.*;
import com.valuetodays.rpgnext.core.MovementState;

/** Pure Java game lifecycle, including the map-to-battle transition. */
public final class GameSession {
    public enum Mode { TITLE, EXPLORING, PAUSED, BATTLE, INVENTORY, SHOP, ENDING }
    public record Marker(String id, String name, Set<TilePosition> tiles) {
        public Marker {
            tiles = Set.copyOf(tiles);
        }
    }
    public static final long SILVER_LIMIT = 9_999_999L;

    /** Actual victory credit, after applying the shared silver limit. */
    public record Reward(int experience, int silver) {}

    private long creditExact(long amount) {
        if (amount < 0 || amount > SILVER_LIMIT - silver) {
            throw new ArithmeticException("Silver limit exceeded");
        }
        return silver + amount;
    }

    private final ContentPack content;
    private final ChapterOneMapContent chapterMapContent;
    private final SceneActorIdentities actorIdentities;
    private final ChapterRoute route;
    private final String endingFlag;
    // Derived from the save on load. Only check one flag per frame between chapters.
    private String nextBoundary;
    private final BattleEngine.Choice choice;
    private Mode mode = Mode.TITLE;
    private RuntimeCoordinator runtime;
    private final class PartyRoster {
        final Map<String, CharacterState> characters = new LinkedHashMap<>();
        // EventDefinition permits a single BATTLE per event. Different events can share one encounter.
        final Map<EventKey, String> paidBattles = new LinkedHashMap<>();
        List<String> activeParty = List.of();
        MapLeaderState mapLeader = new MapLeaderState();
        // A single serial event can change several scopes. Only its leader edits are transactional.
        MapLeaderState leaderBeforeEvent;

        void beginLeaderEdit() {
            if (leaderBeforeEvent == null) {
                leaderBeforeEvent = mapLeader;
            }
        }

        void finishEvent(boolean completed) {
            if (!completed && leaderBeforeEvent != null) {
                mapLeader = leaderBeforeEvent;
            }
            leaderBeforeEvent = null;
        }

        record Membership(List<String> active, Map<String, CharacterState> arrivals) {}

        /** Prepare new arrivals and validate the prospective party before the flag commit. */
        Membership prepareFlags(Map<String, Boolean> nextFlags) {
            var nextParty = content.battle().activePartyIds(nextFlags);
            var arrivals = new LinkedHashMap<String, CharacterState>();
            for (var companion : content.battle().companions()) {
                String id = companion.growth().id();
                if (nextParty.contains(id) && !characters.containsKey(id)) {
                    arrivals.put(id, CharacterState.start(companion.growth(), companion.startingLevel()));
                }
            }
            if (!nextParty.equals(activeParty) && nextParty.stream().noneMatch(id ->
                arrivals.getOrDefault(id, characters.get(id)).hp() > 0)) {
                throw new IllegalArgumentException("Membership change would leave no living party member");
            }
            if (this == roster && runtime != null && !runtime.canRepresentLeader(
                mapLeader.retainActive(nextParty).current(nextParty).orElse(null))) {
                throw new IllegalArgumentException("Membership change would duplicate a scene identity");
            }
            if (this == roster && runtime != null && leaderBeforeEvent != null
                && !runtime.canRepresentLeaderAfterScene(
                    leaderBeforeEvent.retainActive(nextParty).current(nextParty).orElse(null))) {
                throw new IllegalArgumentException("Membership change would duplicate the leader on event rollback");
            }
            return new Membership(nextParty, arrivals);
        }

        /** Scene-tail cleanup must be safe before the guarded departure can publish.
         * Membership is deliberately fixed throughout this limited continuation. */
        void validateSceneTail(Map<String, Boolean> projectedFlags, Set<String> remainingActors,
                               List<String> restoreScopes) {
            if (!content.battle().activePartyIds(projectedFlags).equals(activeParty)) {
                throw new IllegalStateException("Guarded scene tail cannot change party membership");
            }
            var projectedLeader = mapLeader;
            for (String scope : restoreScopes) {
                projectedLeader = projectedLeader.release(scope);
                String identity = projectedLeader.current(activeParty).orElse(null);
                if (actorIdentities.conflicts(identity, remainingActors)
                    || (identity != null && activeCatalog().worldNpcHomes().containsKey(identity))) {
                    throw new IllegalStateException("Guarded scene tail would duplicate a restored leader");
                }
            }
        }

        void applyFlags(Map<String, Boolean> nextFlags) {
            var membership = prepareFlags(nextFlags);
            characters.putAll(membership.arrivals());
            activeParty = membership.active();
            mapLeader = mapLeader.retainActive(activeParty);
            if (leaderBeforeEvent != null) {
                // Do not resurrect a departed member's earlier assignment even if they rejoin in this event.
                leaderBeforeEvent = leaderBeforeEvent.retainActive(activeParty);
            }
        }
    }
    private PartyRoster roster = new PartyRoster();
    private BattleCommandSelection selection;
    private Mode inventoryReturn = Mode.EXPLORING;
    private BattleEngine battle;
    private List<CharacterState> battleParticipants = List.of();
    private BattleContent.Encounter encounter;
    private BattleEngine.RoundResult lastRound;
    private long silver;
    private Inventory bag = Inventory.empty();
    private String encounterId;
    private EventKey onceBattle;
    private InventoryContent.Shop shop;
    private String notice = "";
    private String messageNotice = "";
    private final List<ResourceFeedback> resourceFeedback = new ArrayList<>();
    private final List<GameMessage> messages = new ArrayList<>();
    public record TradeOption(String itemId, boolean buy, int price) {}
    public record ItemOption(String itemId, String actorId, boolean unequip) {}

    public GameSession(ContentPack content) {
        this(content, null, bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound));
    }

    public GameSession(ContentPack content, BattleEngine.Choice choice) {
        this(content, null, choice);
    }

    public static GameSession forChapter(ContentPack content, ChapterOneMapContent chapterMapContent) {
        return forChapter(content, chapterMapContent,
            bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound));
    }

    /** Uses the same chapter runtime with an explicit battle random source. */
    public static GameSession forChapter(ContentPack content, ChapterOneMapContent chapterMapContent,
                                         BattleEngine.Choice choice) {
        return new GameSession(content, Objects.requireNonNull(chapterMapContent), choice);
    }

    private GameSession(ContentPack content, ChapterOneMapContent chapterMapContent,
                        BattleEngine.Choice choice) {
        this.content = Objects.requireNonNull(content);
        this.chapterMapContent = chapterMapContent;
        actorIdentities = chapterMapContent == null ? SceneActorIdentities.empty() : chapterMapContent.actorIdentities();
        var knownIdentities = new java.util.HashSet<String>();
        knownIdentities.add(content.battle().heroGrowth().id());
        content.battle().companions().forEach(companion -> knownIdentities.add(companion.growth().id()));
        if (!knownIdentities.containsAll(actorIdentities.bindings().values())
            || !content.battle().heroGrowth().id().equals(actorIdentities.bindings()
                .getOrDefault("player", content.battle().heroGrowth().id()))) {
            throw new IllegalArgumentException("Scene identity differs from playable characters");
        }
        if (activeCatalog().worldNpcHomes().keySet().stream().anyMatch(knownIdentities::contains)) {
            throw new IllegalArgumentException("World NPC identity overlaps playable character");
        }
        route = chapterMapContent == null ? ChapterRoute.single() : chapterMapContent.journal().route();
        endingFlag = route.endingFlag(content.ending().flag());
        var obstacleFlags = activeCatalog().obstacleFlags();
        if (obstacleFlags.contains(content.ending().flag()) || obstacleFlags.contains(endingFlag)
            || content.battle().companions().stream().anyMatch(c -> obstacleFlags.contains(c.membershipFlag()))) {
            throw new IllegalArgumentException("Obstacle flag cannot control party membership or ending");
        }
        this.choice = Objects.requireNonNull(choice);
        if (chapterMapContent != null) {
            ContentPack.validateResourceReferences(chapterMapContent.catalog(), content.battle(), content.inventory(), chapterMapContent.journal());
            content.validateMembershipReferences(content.catalog(), chapterMapContent.catalog());
        } else {
            content.validateMembershipReferences(content.catalog());
        }
    }

    public boolean usesStoryVariables() {
        return !activeCatalog().variables().definitions().isEmpty();
    }

    private EventCatalog activeCatalog() {
        if (chapterMapContent != null) {
            return chapterMapContent.catalog();
        }
        return content.catalog();
    }

    private String activeInitialMap() {
        if (chapterMapContent != null) {
            return chapterMapContent.initialMap();
        }
        return content.initialMap();
    }

    public ContentPack content() { return content; }
    public ChapterOneMapContent chapterMapContent() { return chapterMapContent; }
    public String playerName() {
        return content.battle().heroGrowth().name();
    }
    public ContentPack.MapView mapView() {
        if (runtime == null) {
            throw new IllegalStateException("No active game");
        }
        if (chapterMapContent != null) {
            return chapterMapContent.views().get(runtime.map().id());
        }
        return content.views().get(runtime.map().id());
    }
    public Mode mode() { return mode; }
    public RuntimeCoordinator runtime() { return runtime; }

    public SceneEnvironment.State environment() {
        if (runtime == null) {
            return new SceneEnvironment.State(SceneEnvironment.Weather.CLEAR, SceneEnvironment.Light.DAY, false);
        }
        var active = runtime.presentationEvent();
        var policy = chapterMapContent == null ? SceneEnvironment.empty() : chapterMapContent.environment();
        return policy.resolve(runtime.map().id(),
            active == null ? null : active.eventId(), active == null ? 0 : active.actionIndex() + 1,
            runtime.progress().flags()).apply(runtime.environmentCue());
    }
    public Entry hero() { return heroState() == null ? null : heroState().battleEntry(); }
    public CharacterState heroState() { return roster.characters.get(content.battle().heroGrowth().id()); }
    public long experience() { return heroState() == null ? 0 : heroState().experience(); }
    public List<CharacterState> party() { return roster.activeParty.stream().map(roster.characters::get).toList(); }
    public Map<String, CharacterState> characters() { return Map.copyOf(roster.characters); }

    /** Looks up an acquired character by permanent identity, not the map control entity. */
    public java.util.Optional<CharacterState> characterByIdentity(String identity) {
        return java.util.Optional.ofNullable(roster.characters.get(identity));
    }

    /** Membership is separate from acquisition: a departed character cannot lead. */
    public boolean isActiveIdentity(String identity) {
        return roster.activeParty.contains(identity);
    }
    /** Permanent identity at the map control position; empty when no game is active. */
    public java.util.Optional<String> mapLeaderIdentity() {
        return roster.mapLeader.current(roster.activeParty);
    }

    // Internal model entry points. Story instructions, rendering and persistence are separate stages.
    void assignMapLeader(String scope, String identity) {
        applyMapLeader(roster.mapLeader.assign(scope, identity, roster.activeParty));
    }

    void releaseMapLeader(String scope) {
        applyMapLeader(roster.mapLeader.release(scope));
    }

    private void applyMapLeader(MapLeaderState next) {
        if (!runtime.canRepresentLeader(next.current(roster.activeParty).orElse(null))) {
            throw new IllegalArgumentException("Map leader already represented in scene");
        }
        roster.mapLeader = next;
    }

    private String currentLeader(PartyRoster candidate) {
        return candidate.mapLeader.current(candidate.activeParty).orElse(content.battle().heroGrowth().id());
    }

    public BattleCommandSelection selection() { return selection; }
    public long silver() { return silver; }
    public Inventory bag() { return bag; }
    public InventoryContent.Shop shop() { return shop; }
    public String notice() { return notice; }
    public String inlineNotice() { return notice.equals(messageNotice) ? "" : notice; }

    /** Consume each committed receipt exactly once. Presentation state is never saved. */
    public List<ResourceFeedback> drainResourceFeedback() {
        var result = List.copyOf(resourceFeedback);
        resourceFeedback.clear();
        return result;
    }
    /** One transient notification per actual outcome, never saved or replayed from a notice string. */
    public List<GameMessage> drainMessages() {
        var result = List.copyOf(messages);
        messages.clear();
        return result;
    }

    private void warn(String text) {
        notice = text;
        messageNotice = text;
        messages.add(GameMessage.warn(text));
    }

    public int owned(String id) {
        return bag.count(id) + (int) roster.characters.values().stream().flatMap(a -> a.equipment().values().stream())
            .filter(gear -> gear.id().equals(id)).count();
    }
    public BattleEngine battle() { return battle; }
    public BattleEngine.RoundResult lastRound() { return lastRound; }
    public boolean battleRewardClaimed() {
        return onceBattle != null && roster.paidBattles.containsKey(onceBattle);
    }

    public Reward reward() {
        if (battle == null || battle.result() != BattleEngine.Result.VICTORY) {
            return null;
        }
        return battleRewardClaimed() ? new Reward(0, 0)
            : new Reward(encounter.experience(), (int) Math.min(encounter.silver(), SILVER_LIMIT - silver));
    }

    public boolean battleSilverLimited() {
        var pending = reward();
        return pending != null && !battleRewardClaimed() && pending.silver() < encounter.silver();
    }

    public String objective() {
        if (runtime == null) {
            throw new IllegalStateException("No active game");
        }
        if (chapterMapContent != null) {
            return storyTasks().stream().filter(task -> task.main() && task.state() == StoryJournal.TaskState.ACTIVE)
                .findFirst().map(StoryJournal.TaskView::objective).orElse("探索" + mapView().name());
        }
        return content.objective(runtime.map().id(), runtime.progress().flags());
    }

    public List<StoryJournal.Item> storyItems() {
        if (runtime == null || chapterMapContent == null) {
            return List.of();
        }
        return chapterMapContent.journal().held(runtime.progress().flags());
    }

    public List<StoryJournal.TaskView> storyTasks() {
        if (runtime == null || chapterMapContent == null) {
            return List.of();
        }
        return chapterMapContent.journal().taskViews(runtime.progress().flags());
    }

    /** Render only encounters whose event can still be entered, without exposing debug regions. */
    public List<Marker> markers() {
        if (runtime == null) {
            return List.of();
        }
        var map = runtime.map();
        var active = runtime.activeEvent();
        var result = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (event.repeat() == Repeat.ONCE && runtime.progress().completedOnce().contains(new EventKey(map.id(), event.id()))
                || event.repeat() == Repeat.ONCE_PER_MAP_LOAD && runtime.completedPerLoad().contains(event.id())) {
                continue;
            }
            if (!EventMatcher.nonSpatialConditionsHold(event, runtime.progress().flags(), resources())) {
                continue;
            }
            for (int i = 0; i < event.actions().size(); i++) {
                if (event.actions().get(i) instanceof StartBattle start
                    && event.triggers().getFirst() instanceof PositionTrigger trigger) {
                    // The event can remain active for post-victory dialogue and flag commits.
                    // Its finished battle must not reappear during that continuation.
                    if (active != null && active.eventId().equals(event.id()) && active.actionIndex() > i) {
                        continue;
                    }
                    var tiles = map.regions().get(trigger.regionId()).tiles();
                    if (event.conditions().stream().anyMatch(When.class::isInstance)) {
                        var res = resources();
                        var flags = runtime.progress().flags();
                        tiles = tiles.stream().filter(tile -> EventMatcher.conditionsHold(map, event,
                            "player", Map.of("player", tile), flags, res)).collect(java.util.stream.Collectors.toSet());
                    }
                    if (!tiles.isEmpty()) {
                        result.add(new Marker(start.encounterId(), content.battle().encounter(start.encounterId()).name(), tiles));
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    public boolean completed() {
        return runtime != null && runtime.progress().flag(endingFlag);
    }

    private void enterEndingIfReady() {
        if (!runtime.progress().flag(nextBoundary) || !runtime.canSnapshot()) {
            return;
        }
        // A chapter boundary ends its story scopes, unlike an ordinary map or battle transition.
        if (roster.mapLeader.hasAssignments()) {
            roster.mapLeader = new MapLeaderState();
            runtime.reconcileLeaderAtBoundary();
            if (!runtime.canSnapshot()) {
                return; // An ordinary actor may have to wait for an occupied anchor to become free.
            }
        }
        if (!route.entries().isEmpty()) {
            nextBoundary = route.resume(runtime, endingFlag);
        }
        if (completed()) {
            mode = Mode.ENDING;
        }
    }

    public void leaveEnding() {
        if (mode != Mode.ENDING) {
            throw new IllegalStateException("No completed game");
        }
        runtime = null;
        roster = new PartyRoster();
        bag = Inventory.empty();
        silver = 0;
        resourceFeedback.clear();
        clearBattle();
        mode = Mode.TITLE;
    }

    public boolean canSave() {
        return (mode == Mode.EXPLORING || mode == Mode.PAUSED || mode == Mode.ENDING)
            && runtime != null && runtime.canSnapshot()
            && roster.leaderBeforeEvent == null
            // A chapter boundary must first clear its own scopes, not persist obsolete assignments.
            && (!roster.mapLeader.hasAssignments() || !runtime.progress().flag(nextBoundary));
    }

    public GameSave snapshot() {
        if (!canSave()) {
            throw new IllegalStateException("Game cannot be saved now");
        }
        var saved = new LinkedHashMap<String, GameSave.Person>();
        roster.characters.forEach((id, member) -> saved.put(id, GameSave.Person.of(member)));
        var world = runtime.snapshot();
        // Completed ONCE events already have a permanent admission guard.
        var unfinished = new LinkedHashMap<>(roster.paidBattles);
        unfinished.keySet().removeAll(world.completedOnce());
        return new GameSave(world, saved, bag, silver, roster.mapLeader.savedAssignments(), unfinished);
    }

    /** Rebuild and validate everything before replacing the current session. */
    public void restore(GameSave save) {
        Objects.requireNonNull(save);
        if (mode != Mode.TITLE && mode != Mode.PAUSED && mode != Mode.EXPLORING && mode != Mode.ENDING) {
            throw new IllegalStateException("Cannot load during an active modal scene");
        }
        var world = save.world();
        if (chapterMapContent != null) {
            world = chapterMapContent.staticNpcRelocations().normalize(activeCatalog(), world);
            var journal = chapterMapContent.journal();
            var flags = journal.migrate(world.flags());
            journal.validateState(flags);
            for (var task : journal.tasks()) {
                if (task.plan() != null) {
                    task.plan().validateHistory(activeCatalog(), flags, world.completedOnce());
                }
            }
            world = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(),
                flags, world.completedOnce(), world.completedPerLoad(), world.worldNpcs(), world.localRoutines(), world.variables());
        }
        var nextRoster = new PartyRoster();
        for (var entry : save.paidBattles().entrySet()) {
            var key = entry.getKey();
            var map = activeCatalog().map(key.mapId());
            boolean valid = map.events().stream()
                .filter(event -> event.id().equals(key.eventId()) && event.repeat() == Repeat.ONCE)
                .flatMap(event -> event.actions().stream())
                .anyMatch(action -> action instanceof StartBattle start && start.encounterId().equals(entry.getValue()));
            if (!valid) {
                throw new IllegalArgumentException("Unknown one-time battle receipt: " + key);
            }
        }
        nextRoster.paidBattles.putAll(save.paidBattles());
        var definitions = new LinkedHashMap<String, com.valuetodays.rpgnext.core.character.GrowthDefinition>();
        String heroId = content.battle().heroGrowth().id();
        definitions.put(heroId, content.battle().heroGrowth());
        var nextParty = content.battle().activePartyIds(world.flags());
        for (var companion : content.battle().companions()) {
            definitions.put(companion.growth().id(), companion.growth());
        }
        if (!definitions.keySet().containsAll(save.characters().keySet())
            || !save.characters().keySet().containsAll(nextParty)) {
            throw new IllegalArgumentException("Saved party is incompatible with content");
        }
        var restored = new LinkedHashMap<String, CharacterState>();
        var owned = new LinkedHashMap<>(save.bag().counts());
        owned.keySet().forEach(content.inventory()::item);
        for (var entry : save.characters().entrySet()) {
            var person = entry.getValue();
            var equipment = new LinkedHashMap<Slot, Equipment>();
            for (var gear : person.equipment().entrySet()) {
                if (!(content.inventory().item(gear.getValue()) instanceof Equipment item)) {
                    throw new IllegalArgumentException("Saved equipment is not gear");
                }
                equipment.put(gear.getKey(), item);
                owned.merge(item.id(), 1, Math::addExact);
            }
            restored.put(entry.getKey(), new CharacterState(definitions.get(entry.getKey()), person.experience(),
                person.permanent(), person.hp(), person.mp(), person.statuses(), equipment,
                person.learnedSkillIds().stream().map(content.battle()::skill).toList()));
        }
        if (owned.values().stream().anyMatch(n -> n > Inventory.LIMIT)
            || nextParty.stream().noneMatch(id -> restored.get(id).hp() > 0)) {
            throw new IllegalArgumentException("Invalid saved ownership or defeated party");
        }
        nextRoster.characters.putAll(restored);
        nextRoster.activeParty = nextParty;
        nextRoster.mapLeader = MapLeaderState.restore(save.leaderScopes(), nextParty);
        if (nextRoster.mapLeader.hasAssignments()
            && (world.flags().getOrDefault(endingFlag, false) || route.hasPendingEntry(world))) {
            throw new IllegalArgumentException("Saved leader scopes cross a chapter boundary");
        }
        // Resolve the effective leader before validating map actors. Never rebuild the world
        // under the default identity and then switch, which would admit invalid occupancy.
        var nextRuntime = RuntimeCoordinator.restore(activeCatalog(), world, () -> roster == nextRoster ? resources()
            : resources(nextRoster, save.bag(), save.silver(), Map.of()), nextRoster::applyFlags,
            actorIdentities, () -> currentLeader(nextRoster), nextRoster::finishEvent, nextRoster::validateSceneTail);
        String restoredBoundary = route.resume(nextRuntime, endingFlag);
        nextBoundary = restoredBoundary;
        runtime = nextRuntime;
        roster = nextRoster;
        bag = save.bag();
        silver = save.silver();
        shop = null;
        notice = "";
        resourceFeedback.clear();
        messages.clear();
        messageNotice = "";
        clearBattle();
        mode = completed() ? Mode.ENDING : Mode.EXPLORING;
    }

    public void newGame() {
        var nextRoster = new PartyRoster();
        var hero = CharacterState.start(content.battle().heroGrowth(), 1);
        nextRoster.characters.put(hero.growth().id(), hero);
        nextRoster.applyFlags(Map.of());
        nextBoundary = content.ending().flag();
        runtime = new RuntimeCoordinator(activeCatalog(), activeInitialMap(), (destination, spawn) -> {},
            () -> roster == nextRoster ? resources() : resources(nextRoster, content.inventory().initial(), 0, Map.of()),
            nextRoster::applyFlags, actorIdentities, () -> currentLeader(nextRoster),
            nextRoster::finishEvent, nextRoster::validateSceneTail);
        roster = nextRoster;
        silver = 0;
        bag = content.inventory().initial();
        shop = null;
        notice = "";
        resourceFeedback.clear();
        messages.clear();
        messageNotice = "";
        clearBattle();
        mode = Mode.EXPLORING;
    }

    public void openInventory() {
        if ((mode == Mode.EXPLORING || mode == Mode.PAUSED) && runtime.activeEvent() == null
            && runtime.pendingEvents().isEmpty() && runtime.movement().state("player") == MovementState.IDLE) {
            inventoryReturn = mode;
            mode = Mode.INVENTORY;
        }
    }

    public void closeInventory() {
        if (mode == Mode.INVENTORY) {
            mode = inventoryReturn;
            inventoryReturn = Mode.EXPLORING;
        }
    }

    private CharacterState inventoryMember(String id) {
        if (mode != Mode.INVENTORY || !roster.activeParty.contains(id)) {
            throw new IllegalStateException("Inventory requires an active party member in inventory mode");
        }
        return roster.characters.get(id);
    }

    public void useItem(String itemId, String actorId) {
        var member = inventoryMember(actorId);
        if (!(content.inventory().item(itemId) instanceof Medicine medicine)) {
            throw new IllegalArgumentException("Not medicine");
        }
        var nextBag = bag.remove(itemId, 1);
        var nextMember = member.use(medicine);
        bag = nextBag;
        roster.characters.put(actorId, nextMember);
    }

    /** Character equipment can be edited from the paused menu at a stable exploration boundary. */
    public boolean canManageEquipment() {
        return mode == Mode.INVENTORY || mode == Mode.PAUSED && runtime.activeEvent() == null
            && runtime.pendingEvents().isEmpty() && runtime.movement().state("player") == MovementState.IDLE;
    }

    private CharacterState equipmentMember(String id) {
        if (!canManageEquipment() || !roster.activeParty.contains(id)) {
            throw new IllegalStateException("Equipment requires an active party member at a safe boundary");
        }
        return roster.characters.get(id);
    }

    public void equip(String itemId, String actorId) {
        var member = equipmentMember(actorId);
        if (!(content.inventory().item(itemId) instanceof Equipment gear)) {
            throw new IllegalArgumentException("Not equipment");
        }
        var nextBag = bag.remove(itemId, 1);
        var old = member.equipment().get(gear.slot());
        if (old != null) {
            nextBag = nextBag.add(old.id(), 1);
        }
        var nextMember = member.equip(gear);
        bag = nextBag;
        roster.characters.put(actorId, nextMember);
    }

    public void unequip(String actorId, Slot slot) {
        var member = equipmentMember(actorId);
        var old = member.equipment().get(slot);
        if (old == null) {
            throw new IllegalArgumentException("Empty equipment slot");
        }
        var nextBag = bag.add(old.id(), 1);
        var nextMember = member.unequip(slot);
        bag = nextBag;
        roster.characters.put(actorId, nextMember);
    }

    public List<ItemOption> itemOptions() {
        var options = new ArrayList<ItemOption>();
        for (var member : party()) {
            for (String id : bag.counts().keySet().stream().sorted().toList()) {
                var item = content.inventory().item(id);
                if (item instanceof Equipment gear && gear.allows(member.growth().id())
                    && !gear.equals(member.equipment().get(gear.slot()))) {
                    options.add(new ItemOption(id, member.growth().id(), false));
                } else if (item instanceof Medicine medicine) {
                    try {
                        member.use(medicine);
                        options.add(new ItemOption(id, member.growth().id(), false));
                    } catch (IllegalArgumentException ignored) {
                        // Dead target or no effective change: do not expose invalid options.
                    }
                }
            }
            for (Slot slot : Slot.values()) {
                var gear = member.equipment().get(slot);
                if (gear != null) {
                    options.add(new ItemOption(gear.id(), member.growth().id(), true));
                }
            }
        }
        return List.copyOf(options);
    }

    public void applyItemOption(ItemOption option) {
        if (!itemOptions().contains(option)) {
            throw new IllegalArgumentException("Invalid item option");
        }
        var item = content.inventory().item(option.itemId());
        if (item instanceof Equipment gear) {
            if (option.unequip()) {
                unequip(option.actorId(), gear.slot());
            } else {
                equip(option.itemId(), option.actorId());
            }
        } else {
            useItem(option.itemId(), option.actorId());
        }
    }

    /** Cap total owned quantity including equipped items; excess drops are discarded. */
    private Inventory victoryBag() {
        if (battleRewardClaimed()) {
            return bag;
        }
        var next = bag;
        for (var drop : content.inventory().drops(encounterId).entrySet()) {
            long equipped = roster.characters.values().stream().flatMap(a -> a.equipment().values().stream())
                .filter(gear -> gear.id().equals(drop.getKey())).count();
            int room = Inventory.LIMIT - next.count(drop.getKey()) - (int) equipped;
            next = next.add(drop.getKey(), Math.max(0, Math.min(room, drop.getValue())));
        }
        return next;
    }

    public Map<String, Integer> pendingDrops() {
        if (reward() == null) {
            return Map.of();
        }
        var next = victoryBag();
        var result = new LinkedHashMap<String, Integer>();
        next.counts().forEach((id, count) -> {
            if (count > bag.count(id)) {
                result.put(id, count - bag.count(id));
            }
        });
        return Map.copyOf(result);
    }

    public List<Marker> lootMarkers() {
        if (runtime == null) {
            return List.of();
        }
        var map = runtime.map();
        var markers = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (!runtime.progress().completedOnce().contains(new EventKey(map.id(), event.id()))
                && event.actions().getFirst() instanceof GrantLoot
                && event.triggers().getFirst() instanceof RegionInteraction region
                && markerConditions(event)) {
                markers.add(new Marker(event.id(), "宝箱", map.regions().get(region.regionId()).tiles()));
            }
        }
        return List.copyOf(markers);
    }

    /** Visible investigation points only when their dialogue event is eligible. */
    public List<Marker> investigationMarkers() {
        if (runtime == null) {
            return List.of();
        }
        var map = runtime.map();
        var result = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (event.repeat() == Repeat.ONCE && runtime.progress().completedOnce().contains(new EventKey(map.id(), event.id()))
                || event.repeat() == Repeat.ONCE_PER_MAP_LOAD && runtime.completedPerLoad().contains(event.id())) {
                continue;
            }
            if (!markerConditions(event)) {
                continue;
            }
            if (event.actions().getFirst() instanceof Say) {
                for (var trigger : event.triggers()) {
                    if (trigger instanceof RegionInteraction region) {
                        result.add(new Marker(event.id(), "调查", map.regions().get(region.regionId()).tiles()));
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    /** Explicitly selected event IDs on the current map; no implicit story disclosure. */
    public List<InteractionTargets.Marker> eventInteractionTargets(Set<String> eventIds) {
        var selected = Set.copyOf(eventIds);
        if (mode != Mode.EXPLORING || runtime == null || selected.isEmpty()) {
            return List.of();
        }
        return InteractionTargets.collect(runtime, resources(), event -> selected.contains(event.id()));
    }

    /** Explicit map hints are only visible during free exploration. */
    public List<TaskInteractionMarkers.Marker> taskMarkers() {
        if (mode != Mode.EXPLORING || runtime == null) {
            return List.of();
        }
        return TaskInteractionMarkers.collect(runtime, resources());
    }

    /** Older external packs retain the legacy exploration UI until they declare task hints. */
    public boolean hasTaskHints() {
        return chapterMapContent != null && chapterMapContent.catalog().maps().values().stream().flatMap(map -> map.events().stream())
            .anyMatch(event -> event.taskHint() != TaskHint.NONE);
    }

    /** Visible world objects are not HUD hints and persist through active map dialogue. */
    public List<MapObjectCatalog.Definition> visibleMapObjects() {
        if (runtime == null || chapterMapContent == null) {
            return List.of();
        }
        return chapterMapContent.objects().visible(runtime, resources());
    }

    /** Pure projection of the persisted successful chest event; never creates a new save field. */
    public boolean mapObjectOpened(MapObjectCatalog.Definition object) {
        return MapObjectCatalog.isOpened(runtime, object);
    }

    /** Shop presentation follows actual event eligibility without mutating the runtime. */
    public List<ShopInteractionMarkers.Marker> shopMarkers() {
        if (mode != Mode.EXPLORING || runtime == null) {
            return List.of();
        }
        return ShopInteractionMarkers.collect(runtime, resources());
    }

    public List<Marker> restMarkers() {
        if (runtime == null) {
            return List.of();
        }
        var map = runtime.map();
        var result = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (event.actions().getFirst() instanceof RestParty
                && event.triggers().getFirst() instanceof RegionInteraction region
                && markerConditions(event)
                && (event.repeat() != Repeat.ONCE || !runtime.progress().completedOnce().contains(new EventKey(map.id(), event.id())))
                && (event.repeat() != Repeat.ONCE_PER_MAP_LOAD || !runtime.completedPerLoad().contains(event.id()))) {
                result.add(new Marker(event.id(), "休整", map.regions().get(region.regionId()).tiles()));
            }
        }
        return List.copyOf(result);
    }

    private void rest(RestParty rest) {
        if (silver < rest.price()) {
            warn("银两不足，无法休整");
            runtime.completeSessionAction(false);
            return;
        }
        var next = new LinkedHashMap<String, CharacterState>();
        for (var member : party()) {
            next.put(member.growth().id(), member.restoredAtCamp());
        }
        if (next.entrySet().stream().allMatch(e -> e.getValue().equals(roster.characters.get(e.getKey())))) {
            notice = "队伍状态良好，无需休整";
            runtime.completeSessionAction(true);
            return;
        }
        silver -= rest.price();
        roster.characters.putAll(next);
        notice = "休整完成，队伍已恢复";
        runtime.completeSessionAction(true);
        if (rest.price() > 0) {
            resourceFeedback.add(ResourceFeedback.money(-rest.price()));
        }
    }

    private boolean markerConditions(EventDefinition event) {
        if (event.conditions().stream().noneMatch(When.class::isInstance)) {
            return EventMatcher.nonSpatialConditionsHold(event, runtime.progress().flags(), resources());
        }
        return EventMatcher.conditionsHold(runtime.map(), event, "player", runtime.movement().positions(),
            runtime.progress().flags(), resources());
    }

    /** Shared read-only condition snapshot for runtime and development diagnostics. */
    public EventMatcher.Resources conditionResources() {
        return resources();
    }

    private EventMatcher.Resources resources() {
        return resources(roster, bag, silver, runtime == null ? Map.of() : runtime.progress().variables());
    }

    private EventMatcher.Resources resources(PartyRoster source, Inventory inventory, long coins,
                                             Map<String, Integer> variables) {
        var hero = source.characters.get(content.battle().heroGrowth().id());
        Set<String> worn = hero == null || hero.equipment().isEmpty() ? Set.of()
            : hero.equipment().values().stream().map(Equipment::id).collect(java.util.stream.Collectors.toSet());
        var characters = new LinkedHashMap<String, StoryStateCondition.CharacterFacts>();
        for (String id : source.activeParty) {
            var state = source.characters.get(id);
            characters.put(id, new StoryStateCondition.CharacterFacts(state.level(), state.hp(),
                state.statuses().contains(BattleEngine.Status.POISON),
                state.skills().stream().map(skill -> skill.id()).collect(java.util.stream.Collectors.toSet())));
        }
        var tasks = chapterMapContent == null ? Map.<String, StoryJournal.Task>of()
            : chapterMapContent.journal().tasks().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                StoryJournal.Task::id, task -> task));
        var facts = new StoryStateCondition.Facts(characters, source.mapLeader.current(source.activeParty).orElse(null), tasks);
        return new EventMatcher.Resources(coins, inventory.counts(), Set.copyOf(source.activeParty), worn, variables, facts);
    }

    private boolean resourceGuard(ResourceChange resource) {
        if (resource.transition() == null) {
            return true;
        }
        if (resource.transition().expected().entrySet().stream()
            .anyMatch(entry -> runtime.progress().flag(entry.getKey()) != entry.getValue())) {
            notice = "当前无法交易";
            runtime.completeSessionAction(false);
            return false;
        }
        var projected = new LinkedHashMap<>(runtime.progress().flags());
        projected.putAll(resource.transition().updates());
        try {
            roster.prepareFlags(projected);
        } catch (IllegalArgumentException rejected) {
            notice = "队伍变更不符合条件";
            runtime.completeSessionAction(false);
            return false;
        }
        return true;
    }

    private void changeMoney(MoneyChange money) {
        if (!resourceGuard(money)) {
            return;
        }
        if (!money.gain() && silver < money.amount()) {
            warn("银两不足，无法支付");
            runtime.completeSessionAction(false);
            return;
        }
        long next;
        try {
            next = money.gain() ? creditExact(money.amount()) : silver - money.amount();
        } catch (ArithmeticException rejected) {
            warn("银两超限，无法领取");
            runtime.completeSessionAction(false);
            return;
        }
        // The terminal action owns ALL locks; no other scene can change the checked guards.
        // Commit flags and ONCE completion in the same synchronous frame as the balance.
        silver = next;
        runtime.completeSessionAction(true);
        notice = "";
        resourceFeedback.add(ResourceFeedback.money(money.gain() ? money.amount() : -money.amount()));
    }

    private void changeItem(ItemChange item) {
        if (!resourceGuard(item)) {
            return;
        }
        var definition = content.inventory().item(item.itemId());
        Inventory next;
        try {
            if (item.gain()) {
                if (item.quantity() > Inventory.LIMIT - owned(item.itemId())) {
                    throw new IllegalArgumentException("Inventory full");
                }
                next = bag.add(item.itemId(), item.quantity());
            } else {
                next = bag.remove(item.itemId(), item.quantity());
            }
        } catch (IllegalArgumentException rejected) {
            warn(item.gain() ? "背包已满，无法领取" : "物品数量不足");
            runtime.completeSessionAction(false);
            return;
        }
        bag = next;
        runtime.completeSessionAction(true);
        notice = "";
        resourceFeedback.add(ResourceFeedback.item(definition.name(), item.gain() ? item.quantity() : -item.quantity()));
    }

    private void gainExperience(ExperienceGain xp) {
        if (!resourceGuard(xp)) {
            return;
        }
        var targets = xp.target().equals("PARTY") ? roster.activeParty : List.of(xp.target());
        if (!roster.activeParty.containsAll(targets) || targets.isEmpty()) {
            notice = "人物不在队伍中";
            runtime.completeSessionAction(false);
            return;
        }
        var next = new LinkedHashMap<String, CharacterState>();
        try {
            for (String id : targets) {
                next.put(id, roster.characters.get(id).gainExperience(xp.amount()));
            }
        } catch (ArithmeticException | IllegalArgumentException rejected) {
            notice = "经验超限，无法领取";
            runtime.completeSessionAction(false);
            return;
        }
        roster.characters.putAll(next);
        runtime.completeSessionAction(true);
        notice = "获得经验：" + xp.amount();
    }

    private void changeCharacter(ResourceChange resource, String target,
                                 java.util.function.UnaryOperator<CharacterState> operation,
                                 String successNotice) {
        if (!resourceGuard(resource)) {
            return;
        }
        var targets = target.equals("PARTY") ? roster.activeParty : List.of(target);
        if (targets.isEmpty() || !roster.activeParty.containsAll(targets)) {
            notice = "人物不在队伍中";
            runtime.completeSessionAction(false);
            return;
        }
        var next = new LinkedHashMap<String, CharacterState>();
        try {
            for (String id : targets) {
                next.put(id, operation.apply(roster.characters.get(id)));
            }
        } catch (ArithmeticException | IllegalArgumentException rejected) {
            notice = "人物属性超限，无法提升";
            runtime.completeSessionAction(false);
            return;
        }
        // A no-effect recovery succeeds intentionally (e.g. healthy party reaches a healer).
        // Guarded story progression must not depend on whether healing happened to be necessary.
        roster.characters.putAll(next);
        runtime.completeSessionAction(true);
        notice = successNotice;
    }

    private void learnSkill(LearnSkill learn) {
        if (!resourceGuard(learn)) {
            return;
        }
        if (!roster.activeParty.contains(learn.target())) {
            notice = "人物不在队伍中";
            runtime.completeSessionAction(false);
            return;
        }
        var skill = content.battle().skill(learn.skillId());
        var member = roster.characters.get(learn.target());
        if (member.hasSkill(skill.id())) {
            notice = "人物已学会该武学";
            runtime.completeSessionAction(false);
            return;
        }
        CharacterState next;
        try {
            next = member.learnSkill(skill);
        } catch (IllegalArgumentException rejected) {
            notice = "无法学习武学";
            runtime.completeSessionAction(false);
            return;
        }
        roster.characters.put(learn.target(), next);
        runtime.completeSessionAction(true);
        notice = "学会武学：" + skill.name();
    }

    private void resourceTransaction(ResourceTransaction transaction) {
        if (!resourceGuard(transaction)) {
            return;
        }
        var input = new ResourceTransactionPreparation.State(silver, bag, roster.characters, Set.copyOf(roster.activeParty));
        var result = ResourceTransactionPreparation.prepare(transaction.spec(), input, content.inventory(), content.battle());
        if (result instanceof ResourceTransactionPreparation.Rejected failure) {
            warn(switch (failure.reason()) {
                case INSUFFICIENT_MONEY -> "银两不足，无法支付";
                case INSUFFICIENT_ITEM -> "物品数量不足";
                case MONEY_OVERFLOW -> "银两超限，无法领取";
                case ITEM_CAPACITY -> "背包已满，无法领取";
                case INACTIVE_CHARACTER -> "人物不在队伍中";
                case SKILL_ALREADY_KNOWN -> "人物已学会该武学";
                case SKILL_LIMIT_OR_CONFLICT -> "无法学习武学";
                case UNKNOWN_ITEM, QUEST_ITEM, UNKNOWN_CHARACTER, UNKNOWN_SKILL -> "资源配置无效";
            });
            runtime.completeSessionAction(false);
            return;
        }
        var prepared = (ResourceTransactionPreparation.Prepared) result;
        if (prepared.silver() > SILVER_LIMIT) {
            warn("银两超限，无法领取");
            runtime.completeSessionAction(false);
            return;
        }
        var receipts = new ArrayList<ResourceFeedback>();
        var skills = new ArrayList<String>();
        for (var operation : transaction.spec().operations()) {
            if (operation instanceof MoneyChange money) {
                receipts.add(ResourceFeedback.money(money.gain() ? money.amount() : -money.amount()));
            } else if (operation instanceof ItemChange item) {
                receipts.add(ResourceFeedback.item(content.inventory().item(item.itemId()).name(),
                    item.gain() ? item.quantity() : -item.quantity()));
            } else if (operation instanceof LearnSkill learn) {
                skills.add(content.battle().skill(learn.skillId()).name());
            }
        }
        // The exclusive terminal action has no yield between guard, preparation and publication.
        // Learning cannot change HP, equipment or identity, so the preflighted flag/membership
        // constraints still hold. Publish before the scheduler drains to the next eligible event.
        silver = prepared.silver();
        bag = prepared.bag();
        roster.characters.putAll(prepared.changedCharacters());
        runtime.completeSessionAction(true);
        notice = skills.isEmpty() ? "" : "学会武学：" + String.join("、", skills);
        resourceFeedback.addAll(receipts);
    }

    private void collect(GrantLoot loot) {
        var next = bag;
        long nextSilver;
        try {
            for (var item : loot.items().entrySet()) {
                if (item.getValue() > Inventory.LIMIT - owned(item.getKey())) {
                    throw new IllegalArgumentException("Inventory full");
                }
                next = next.add(item.getKey(), item.getValue());
            }
            nextSilver = creditExact(loot.silver());
        } catch (IllegalArgumentException | ArithmeticException rejected) {
            warn("背包已满或银两超限，整理后再领取");
            runtime.completeSessionAction(false);
            return;
        }
        // All quantity and arithmetic checks complete before publishing the reward.
        bag = next;
        silver = nextSilver;
        notice = "";
        runtime.completeSessionAction(true);
        loot.items().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(item ->
            resourceFeedback.add(ResourceFeedback.item(content.inventory().item(item.getKey()).name(), item.getValue())));
        if (loot.silver() > 0) {
            resourceFeedback.add(ResourceFeedback.money(loot.silver()));
        }
    }

    public List<TradeOption> tradeOptions() {
        if (mode != Mode.SHOP) {
            return List.of();
        }
        var result = new ArrayList<TradeOption>();
        for (String id : shop.prices().keySet().stream().sorted().toList()) {
            var price = shop.prices().get(id);
            result.add(new TradeOption(id, true, price.buy()));
            if (price.sell() > 0 && bag.count(id) > 0) {
                result.add(new TradeOption(id, false, price.sell()));
            }
        }
        return List.copyOf(result);
    }

    public void trade(String id, boolean buy, int quantity) {
        if (mode != Mode.SHOP) {
            throw new IllegalStateException("No open shop");
        }
        var price = shop.prices().get(id);
        if (price == null || quantity < 1 || quantity > Inventory.LIMIT || !buy && price.sell() == 0) {
            throw new IllegalArgumentException("Unavailable trade");
        }
        long amount = (long) quantity * (buy ? price.buy() : price.sell());
        Inventory next;
        long nextSilver;
        if (buy) {
            if (amount > silver) {
                throw new IllegalArgumentException("Insufficient silver");
            }
            if (quantity > Inventory.LIMIT - owned(id)) {
                throw new IllegalArgumentException("Inventory full");
            }
            next = bag.add(id, quantity);
            nextSilver = silver - amount;
        } else {
            next = bag.remove(id, quantity);
            nextSilver = creditExact(amount);
        }
        bag = next;
        silver = nextSilver;
        resourceFeedback.add(ResourceFeedback.money(buy ? -amount : amount));
    }

    public void closeShop() {
        if (mode != Mode.SHOP) {
            throw new IllegalStateException("No open shop");
        }
        runtime.completeSessionAction(true);
        shop = null;
        mode = Mode.EXPLORING;
        notice = "";
    }

    public void pause() {
        if (mode == Mode.EXPLORING) {
            mode = Mode.PAUSED;
        }
    }

    public void resume() {
        if (mode == Mode.PAUSED) {
            mode = Mode.EXPLORING;
        }
    }

    public void update(double elapsed, RuntimeCoordinator.Input input) {
        if (mode == Mode.EXPLORING) {
            if (!input.blockPlayerControl() && (input.pressed() != null || input.interact())) {
                notice = "";
            }
            runtime.advanceFrame(elapsed, input);
            if (runtime.sessionRequest() instanceof OpenShop open) {
                shop = content.inventory().shop(open.shopId());
                mode = Mode.SHOP;
                return;
            }
            if (runtime.sessionRequest() instanceof RestParty rest) {
                rest(rest);
                return;
            }
            if (runtime.sessionRequest() instanceof SetMapLeader set) {
                if (!isActiveIdentity(set.target())) {
                    notice = "人物不在队伍中";
                    runtime.completeSessionAction(false);
                    return;
                }
                try {
                    roster.beginLeaderEdit();
                    assignMapLeader(set.scope(), set.target());
                } catch (IllegalArgumentException conflict) {
                    notice = "人物已在场景中";
                    runtime.completeSessionAction(false);
                    return;
                }
                runtime.completeSessionAction(true);
                return;
            }
            if (runtime.sessionRequest() instanceof RestoreMapLeader restore) {
                try {
                    roster.beginLeaderEdit();
                    releaseMapLeader(restore.scope());
                } catch (IllegalArgumentException conflict) {
                    notice = "人物已在场景中";
                    runtime.completeSessionAction(false);
                    return;
                }
                runtime.completeSessionAction(true);
                return;
            }
            if (runtime.sessionRequest() instanceof MoneyChange money) {
                changeMoney(money);
                return;
            }
            if (runtime.sessionRequest() instanceof ItemChange item) {
                changeItem(item);
                return;
            }
            if (runtime.sessionRequest() instanceof ExperienceGain xp) {
                gainExperience(xp);
                return;
            }
            if (runtime.sessionRequest() instanceof Recovery recovery) {
                changeCharacter(recovery, recovery.target(), member -> member.recover(
                    recovery.hp(), recovery.mp(), recovery.curePoison(), recovery.revive()), "人物恢复完成");
                return;
            }
            if (runtime.sessionRequest() instanceof AttributeGain gain) {
                changeCharacter(gain, gain.target(), member -> member.gainPermanent(gain.bonus()), "人物永久属性提升");
                return;
            }
            if (runtime.sessionRequest() instanceof LearnSkill learn) {
                learnSkill(learn);
                return;
            }
            if (runtime.sessionRequest() instanceof ResourceTransaction transaction) {
                resourceTransaction(transaction);
                return;
            }
            if (runtime.sessionRequest() instanceof GrantLoot loot) {
                collect(loot);
                return;
            }
            if (runtime.battleRequest() != null) {
                var request = runtime.battleRequest();
                var participants = party().stream()
                    .filter(member -> !request.excluded().contains(member.growth().id())).toList();
                if (!request.excluded().isEmpty()
                    && (!roster.activeParty.containsAll(request.excluded())
                        || participants.stream().noneMatch(member -> member.hp() > 0))) {
                    runtime.rejectBattle();
                    warn("无法开始战斗：参战队员不符合要求");
                    return;
                }
                var map = runtime.map();
                String eventId = runtime.activeEvent().eventId();
                var event = map.events().stream().filter(e -> e.id().equals(eventId)).findFirst().orElseThrow();
                onceBattle = event.repeat() == Repeat.ONCE ? new EventKey(map.id(), eventId) : null;
                encounterId = request.encounterId();
                encounter = content.battle().encounter(encounterId);
                var entries = new ArrayList<Entry>();
                participants.stream().map(CharacterState::battleEntry).forEach(entries::add);
                entries.addAll(encounter.enemies());
                var medicines = new LinkedHashMap<String, Medicine>();
                for (var item : content.inventory().items().values()) {
                    if (item instanceof Medicine medicine
                        && medicine.permanent().equals(com.valuetodays.rpgnext.core.character.Attributes.ZERO)) {
                        medicines.put(medicine.id(), medicine);
                    }
                }
                battle = new BattleEngine(entries, choice, bag, medicines, encounter.escapeChance(), encounter.phases());
                battleParticipants = participants;
                selection = new BattleCommandSelection(battle);
                lastRound = null;
                mode = Mode.BATTLE;
            } else {
                enterEndingIfReady();
            }
        }
    }

    public BattleEngine.RoundResult resolveRound(List<BattleEngine.Command> commands) {
        if (mode != Mode.BATTLE) {
            throw new IllegalStateException("No active battle");
        }
        lastRound = battle.resolve(commands);
        bag = battle.bag();
        selection = new BattleCommandSelection(battle);
        return lastRound;
    }

    public void confirmBattlePhase(BattleEngine.Transition token) {
        if (mode != Mode.BATTLE) {
            throw new IllegalStateException("No active battle");
        }
        battle.confirmTransition(token);
        selection = new BattleCommandSelection(battle);
        lastRound = null;
    }

    /** One acknowledgement commits victory rewards and the map event, or abandons a lost game. */
    public void acknowledgeBattle() {
        if (mode != Mode.BATTLE || battle.result() == BattleEngine.Result.ONGOING) {
            throw new IllegalStateException("No finished battle");
        }
        if (battle.result() == BattleEngine.Result.VICTORY) {
            var credit = reward();
            long nextSilver = creditExact(credit.silver());
            var nextBag = victoryBag();
            var updated = new LinkedHashMap<String, CharacterState>();
            for (var member : battleParticipants) {
                var view = battle.combatant(member.growth().id());
                // Re-entry still commits combat costs and persistent statuses, including for fallen allies.
                var result = member.afterBattle(view);
                updated.put(member.growth().id(), battleRewardClaimed() ? result : result.gainExperience(credit.experience()));
            }
            // Victory has already resolved. Membership changes after the battle must see actual HP.
            roster.characters.putAll(updated);
            silver = nextSilver;
            bag = nextBag;
            if (onceBattle != null) {
                roster.paidBattles.put(onceBattle, encounterId);
            }
            runtime.completeBattle(true);
            mode = Mode.EXPLORING;
        } else if (battle.result() == BattleEngine.Result.ESCAPED) {
            var updated = new LinkedHashMap<String, CharacterState>();
            for (var member : battleParticipants) {
                updated.put(member.growth().id(), member.afterBattle(battle.combatant(member.growth().id())));
            }
            runtime.escapeBattle();
            roster.characters.putAll(updated);
            bag = battle.bag();
            mode = Mode.EXPLORING;
        } else {
            runtime.completeBattle(false);
            runtime = null;
            roster = new PartyRoster();
            silver = 0;
            bag = Inventory.empty();
            resourceFeedback.clear();
            messages.clear();
            messageNotice = "";
            mode = Mode.TITLE;
        }
        clearBattle();
        if (mode == Mode.EXPLORING) {
            enterEndingIfReady();
        }
    }

    private void clearBattle() {
        battle = null;
        battleParticipants = List.of();
        selection = null;
        encounter = null;
        encounterId = null;
        onceBattle = null;
        lastRound = null;
    }
}


