package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.DynamicObstacles;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.MovementResult;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.StoryJournal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class DynamicObstacleCatalogTest {
    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static final CollisionMap COLLISION = new CollisionMap(new TileMap(8, 8, 32), Set.of(t(7, 7)));
    private static final String FLAG = "gate_open";
    private static final TilePosition GATE = t(3, 3);
    private static final Map<String, GridRegion> REGIONS = Map.of("gate", GridRegion.tile("gate", GATE));

    private static DynamicObstacles.Group group(String flag, TilePosition tile) {
        return new DynamicObstacles.Group("gate", List.of(tile), flag, false);
    }

    private static EventMap map(String id, List<DynamicObstacles.Group> groups, List<EventDefinition> events) {
        return new EventMap(id, COLLISION, t(0, 0), Map.of(), REGIONS, events,
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of(), groups);
    }

    private static EventDefinition interaction(String id, List<Action> actions) {
        return new EventDefinition(id, List.of(new RegionInteraction("gate")), List.of(), actions,
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
    }

    private static EventCatalog catalog(EventMap a, EventMap b) {
        return new EventCatalog(Map.of(a.id(), a, b.id(), b));
    }

    @Test void immutableMapMetadataAndExistingConstructorRemainValueEquivalent() {
        var groups = new ArrayList<>(List.of(group(FLAG, GATE)));
        var a = map("a", groups, List.of());
        groups.clear();
        assertEquals(List.of(group(FLAG, GATE)), a.obstacleGroups());
        assertThrows(UnsupportedOperationException.class, () -> a.obstacleGroups().clear());
        assertEquals(COLLISION, a.dynamicObstacles().collision());
        assertTrue(a.dynamicObstacles().isBlocked(GATE, ignored -> false));
        assertEquals(a, map("a", List.of(group(FLAG, GATE)), List.of()));
        var old = new EventMap("a", COLLISION, t(0, 0), Map.of(), REGIONS, List.of());
        assertEquals(old, map("a", List.of(), List.of()));
        assertTrue(old.obstacleGroups().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> map("a", List.of(group(FLAG, t(7, 7))), List.of()));
    }

    @Test void protectsPlayerNpcAndExplicitTemporarySpawnEvenWhenNormallyOpen() {
        var openAtSpawn = new DynamicObstacles.Group("gate", List.of(t(0, 0)), FLAG, true);
        assertThrows(IllegalArgumentException.class, () -> map("a", List.of(openAtSpawn), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new EventMap("a", COLLISION, t(0, 0),
            Map.of("npc", GATE), REGIONS, List.of(), Map.of(), Set.of("npc"), Map.of(), Set.of(), Map.of(),
            List.of(group(FLAG, GATE))));
        var scene = interaction("scene", List.of(new SpawnActor("npc", GATE, DOWN), new DespawnActor("npc")));
        var failure = assertThrows(IllegalArgumentException.class, () -> new EventMap("a", COLLISION, t(0, 0),
            Map.of("npc", t(2, 2)), REGIONS, List.of(scene), Map.of(), Set.of("npc"), Map.of(), Set.of(), Map.of(),
            List.of(group(FLAG, GATE))));
        assertTrue(failure.getMessage().contains("scene spawn"));
    }

    @Test void flagIsUniqueAcrossMapsAndCannotBeIntegerVariableOrPresenceRule() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var b = map("b", List.of(group("other_gate_open", GATE)), List.of());
        assertEquals(Set.of(FLAG, "other_gate_open"), catalog(a, b).obstacleFlags());
        assertThrows(IllegalArgumentException.class, () -> catalog(a, map("b", List.of(group(FLAG, GATE)), List.of())));
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", a),
            new StoryVariables(Map.of(FLAG, new StoryVariables.Definition(0, 0, 1)))));
        var presence = new EventMap("b", COLLISION, t(0, 0), Map.of("npc", t(2, 2)), REGIONS, List.of(),
            Map.of("npc", List.of(new FlagCondition(FLAG, true))));
        var failure = assertThrows(IllegalArgumentException.class, () -> catalog(a, presence));
        assertTrue(failure.getMessage().contains("NPC presence"));
    }

    @Test void ordinaryDirectNestedAndTransactionalWritersAreRejectedAcrossMaps() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var transition = new CommitFlags(Map.of(FLAG, false), Map.of(FLAG, true));
        var choice = new DialogueChoice("Choose", List.of(
            new DialogueOption("yes", "Yes", List.of(new SetFlag(FLAG, true))),
            new DialogueOption("no", "No", List.of(new Wait(0)))));
        var txn = new ResourceTransaction(new ResourceTransactionSpec(List.of(new MoneyChange(true, 1, null)),
            transition));
        for (var action : List.<Action>of(new SetFlag(FLAG, true), choice, transition,
            new MoneyChange(true, 1, transition), txn)) {
            var b = map("b", List.of(), List.of(interaction("write", List.of(action))));
            var failure = assertThrows(IllegalArgumentException.class, () -> catalog(a, b));
            assertTrue(failure.getMessage().contains("Ordinary action cannot write obstacle flag"));
        }
    }

    @Test void conditionsAndOrdinaryRegionAndRoutineWaypointRemainLegal() {
        var reader = new EventDefinition("read", List.of(new RegionInteraction("gate")),
            List.of(new FlagCondition(FLAG, true)), List.of(new ShowMessage("Open")));
        var routine = new NpcRoutine(List.of(new NpcRoutine.Move(GATE), new NpcRoutine.Wait(.1)));
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("npc", t(2, 2)), REGIONS, List.of(reader),
            Map.of(), Set.of(), Map.of("npc", routine), Set.of(), Map.of(), List.of(group(FLAG, GATE)));
        assertEquals(Set.of(FLAG), new EventCatalog(Map.of("a", a)).obstacleFlags());
    }

    @Test void protectsTransferArrivalAndDirectedEntryButNotOrdinaryInteractionRegion() {
        var target = map("b", List.of(group(FLAG, GATE)), List.of());
        var arriving = interaction("transfer", List.of(new TransferMap("b", GATE)));
        var a = map("a", List.of(), List.of(arriving));
        var blockedArrival = assertThrows(IllegalArgumentException.class, () -> catalog(a, target));
        assertTrue(blockedArrival.getMessage().contains("transfer arrival"));

        var door = new EventDefinition("door", List.of(new PositionTrigger(Transition.ENTER, "gate")),
            List.of(), List.of(new TransferMap("b", t(0, 0), null, false, false, UP)),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS);
        var source = map("a", List.of(group(FLAG, GATE)), List.of(door));
        var blockedEntry = assertThrows(IllegalArgumentException.class,
            () -> catalog(source, map("b", List.of(), List.of())));
        assertTrue(blockedEntry.getMessage().contains("directed door entry"));
        assertDoesNotThrow(() -> catalog(map("a", List.of(group(FLAG, GATE)),
            List.of(interaction("transfer", List.of(new TransferMap("b", t(0, 0)))))),
            map("b", List.of(), List.of())));
    }

    @Test void protectsBothWorldNpcPassageEndpointsIncludingRoutineCrossings() {
        var crossing = new WorldNpc.Crossing("a", GATE, "b", t(4, 4), UP);
        var routine = new NpcRoutine(List.of(new NpcRoutine.Wait(.1), new NpcRoutine.Cross(crossing)));
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("worker", t(2, 2)), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of("worker", routine), Set.of(), Map.of("worker", new WorldNpc.Slot("char_z", true)),
            List.of());
        var b = new EventMap("b", COLLISION, t(0, 0), Map.of("worker", t(2, 2)), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("worker", new WorldNpc.Slot("char_z", false)),
            List.of());
        assertDoesNotThrow(() -> catalog(a, b));
        var blockedExit = new EventMap("a", COLLISION, t(0, 0), a.npcSpawns(), REGIONS, List.of(),
            Map.of(), Set.of(), a.npcRoutines(), Set.of(), a.worldNpcs(), List.of(group(FLAG, GATE)));
        var blockedArrival = new EventMap("b", COLLISION, t(0, 0), b.npcSpawns(), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of(), Set.of(), b.worldNpcs(), List.of(group(FLAG, crossing.arrival())));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> catalog(blockedExit, b))
            .getMessage().contains("world NPC passage"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> catalog(a, blockedArrival))
            .getMessage().contains("world NPC passage"));
    }

    @Test void runtimeRejectsUnwiredMetadataRatherThanSilentlyIgnoringCollision() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var catalog = new EventCatalog(Map.of("a", a));
        // A's temporary admission guard is superseded by real effective collision.
        var runtime = new RuntimeCoordinator(catalog, "a");
        assertFalse(runtime.movement().isWalkable(GATE));
        assertTrue(runtime.map().collision().isWalkable(GATE));
        assertThrows(IllegalArgumentException.class, () -> runtime.resetMap("a", GATE));
        assertEquals(t(0, 0), runtime.movement().position(EventMap.PLAYER_ID));
        var legacy = new EventCatalog(Map.of("a", map("a", List.of(), List.of())));
        assertDoesNotThrow(() -> new RuntimeCoordinator(legacy, "a"));
    }

    private static RuntimeCoordinator restored(EventCatalog catalog, String mapId, TilePosition player,
                                                Map<String, Boolean> flags) {
        return RuntimeCoordinator.restore(catalog, new RuntimeCoordinator.Snapshot(mapId,
            Map.of(EventMap.PLAYER_ID, player), Map.of(EventMap.PLAYER_ID, RIGHT), flags, Set.of(), Set.of()));
    }

    private static final RuntimeCoordinator.Input PRESS_RIGHT =
        new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of());
    private static final RuntimeCoordinator.Input INTERACT =
        new RuntimeCoordinator.Input(null, null, true, false, List.of());

    @Test void realInputAndRestorationUseSavedFlagsAndMapReloadProjection() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var catalog = catalog(a, map("b", List.of(), List.of()));
        var closed = restored(catalog, "a", t(2, 3), Map.of());
        closed.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        closed.advanceFrame(1, PRESS_RIGHT);
        assertEquals(MovementResult.DYNAMIC_BLOCKED, closed.lastRequest(EventMap.PLAYER_ID).result());
        assertEquals(t(2, 3), closed.movement().position(EventMap.PLAYER_ID));
        assertTrue(closed.movement().reservations().isEmpty());

        var open = restored(catalog, "a", t(2, 3), Map.of(FLAG, true));
        open.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        open.advanceFrame(1, PRESS_RIGHT);
        assertEquals(GATE, open.movement().position(EventMap.PLAYER_ID));
        var saved = open.snapshot();
        var loaded = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved, loaded.snapshot());
        loaded.resetMap("b", t(0, 0));
        loaded.resetMap("a", t(0, 0));
        assertTrue(loaded.movement().isWalkable(GATE));
        assertFalse(new RuntimeCoordinator(catalog, "a").movement().isWalkable(GATE));

        assertThrows(IllegalArgumentException.class, () -> restored(catalog, "a", GATE, Map.of(FLAG, false)));
        assertThrows(IllegalArgumentException.class, () -> restored(catalog, "a", t(2, 3), Map.of("unknown", true)));
    }

    @Test void actualScriptWalkDetoursAroundClosedGateAndUsesDirectOpenRoute() {
        var walk = interaction("walk", List.of(new WalkTo(EventMap.PLAYER_ID, List.of(t(4, 3)), 1)));
        var a = map("a", List.of(group(FLAG, GATE)), List.of(walk));
        var catalog = new EventCatalog(Map.of("a", a));
        var closed = restored(catalog, "a", t(2, 3), Map.of());
        closed.advanceFrame(0, INTERACT);
        assertNotNull(closed.activeEvent());
        assertFalse(closed.movement().reservations().containsKey(GATE));
        closed.advanceFrame(5, RuntimeCoordinator.Input.NONE);
        assertEquals(t(4, 3), closed.movement().position(EventMap.PLAYER_ID));
        assertTrue(closed.progress().completedOnce().contains(new GameProgress.EventKey("a", "walk")));

        var open = restored(catalog, "a", t(2, 3), Map.of(FLAG, true));
        open.advanceFrame(0, INTERACT);
        assertTrue(open.movement().reservations().containsKey(GATE));
        open.advanceFrame(5, RuntimeCoordinator.Input.NONE);
        assertEquals(t(4, 3), open.movement().position(EventMap.PLAYER_ID));
    }

    @Test void routineWaitsAtBlockedWaypointInsteadOfSkippingOrEnteringIt() {
        var routine = new NpcRoutine(List.of(new NpcRoutine.Move(GATE), new NpcRoutine.Wait(.1)));
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("npc", t(2, 3)), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of("npc", routine), Set.of(), Map.of(), List.of(group(FLAG, GATE)));
        var catalog = new EventCatalog(Map.of("a", a));
        var closed = new RuntimeCoordinator(catalog, "a");
        closed.advanceFrame(2, RuntimeCoordinator.Input.NONE);
        assertEquals(t(2, 3), closed.movement().position("npc"));
        assertTrue(closed.movement().reservations().isEmpty());
        var saved = closed.snapshot();
        var open = RuntimeCoordinator.restore(catalog, new RuntimeCoordinator.Snapshot(saved.mapId(),
            saved.positions(), saved.facing(), Map.of(FLAG, true), saved.completedOnce(),
            saved.completedPerLoad(), saved.worldNpcs(), saved.localRoutines(), saved.variables()));
        open.advanceFrame(2, RuntimeCoordinator.Input.NONE);
        assertEquals(GATE, open.movement().position("npc"));
    }

    @Test void interactionMarkerUsesEffectiveStandingTilesButAllowsClosedTarget() {
        var read = interaction("read", List.of(new Wait(0)));
        var a = map("a", List.of(group(FLAG, GATE)), List.of(read));
        var runtime = restored(new EventCatalog(Map.of("a", a)), "a", t(2, 3), Map.of());
        var markers = InteractionTargets.collect(runtime, null, event -> true);
        assertEquals(GATE, markers.getFirst().readyTile());
        var surround = new DynamicObstacles.Group("gate", List.of(t(2, 3), t(4, 3), t(3, 2), t(3, 4)), FLAG, false);
        var b = map("b", List.of(surround), List.of(read));
        var catalog = new EventCatalog(Map.of("b", b));
        assertTrue(InteractionTargets.collect(new RuntimeCoordinator(catalog, "b"), null, event -> true).isEmpty());
        var open = restored(catalog, "b", t(2, 3), Map.of(FLAG, true));
        assertEquals(GATE, InteractionTargets.collect(open, null, event -> true).getFirst().readyTile());
    }

    @Test void offMapWorldNpcPositionIsValidatedAgainstSavedObstacleState() {
        var a = map("a", List.of(), List.of());
        var b = new EventMap("b", COLLISION, t(0, 0), Map.of("worker", t(2, 2)), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("worker", new WorldNpc.Slot("char_z", true)),
            List.of(group(FLAG, GATE)));
        var catalog = catalog(a, b);
        var snapshot = new RuntimeCoordinator(catalog, "a").snapshot();
        var ledger = Map.of("char_z", new WorldNpc.State("b", GATE, DOWN, NpcRoutine.CursorState.START));
        var closed = new RuntimeCoordinator.Snapshot("a", snapshot.positions(), snapshot.facing(),
            Map.of(), Set.of(), Set.of(), ledger, Map.of());
        assertThrows(IllegalArgumentException.class, () -> RuntimeCoordinator.restore(catalog, closed));
        var open = new RuntimeCoordinator.Snapshot("a", snapshot.positions(), snapshot.facing(),
            Map.of(FLAG, true), Set.of(), Set.of(), ledger, Map.of());
        var runtime = RuntimeCoordinator.restore(catalog, open);
        runtime.resetMap("b", t(0, 0));
        assertEquals(GATE, runtime.movement().position("worker"));
    }

    private static EventDefinition toggleEvent(String id, String region, boolean blocked, boolean expectedFlag) {
        return new EventDefinition(id, List.of(new RegionInteraction(region)),
            List.of(new FlagCondition(FLAG, expectedFlag)), List.of(new SetObstacle("gate", blocked)),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
    }

    @Test void dedicatedActionConfirmsCancelsAndIsIdempotentWithoutExtraFlagWrites() {
        var event = new EventDefinition("open", List.of(new RegionInteraction("gate")), List.of(),
            List.of(new ConfirmChoice("Open?"), new SetObstacle("gate", false)),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
        var a = map("a", List.of(group(FLAG, GATE)), List.of(event));
        var catalog = new EventCatalog(Map.of("a", a));
        var saved = new RuntimeCoordinator.Snapshot("a", Map.of(EventMap.PLAYER_ID, t(2, 3)),
            Map.of(EventMap.PLAYER_ID, RIGHT), Map.of(), Set.of(), Set.of());
        var commits = new ArrayList<Map<String, Boolean>>();
        var runtime = RuntimeCoordinator.restore(catalog, saved, () -> null, commits::add);
        runtime.advanceFrame(0, INTERACT);
        assertNotNull(runtime.choicePrompt());
        runtime.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertFalse(runtime.progress().flag(FLAG));
        assertTrue(commits.isEmpty());
        assertFalse(runtime.movement().isWalkable(GATE));

        var confirm = new RuntimeCoordinator.Input(null, null, false, true, List.of());
        runtime.advanceFrame(0, INTERACT);
        runtime.advanceFrame(0, confirm);
        assertTrue(runtime.movement().isWalkable(GATE));
        assertEquals(List.of(Map.of(FLAG, true)), commits);
        runtime.advanceFrame(0, INTERACT);
        runtime.advanceFrame(0, confirm);
        assertEquals(1, commits.size());
        assertTrue(runtime.history().stream().anyMatch(trace -> "SET_OBSTACLE".equals(trace.actionType())
            && trace.outcome() == EventScheduler.Outcome.SUCCESS && trace.detail().contains("unchanged")));
        var restored = RuntimeCoordinator.restore(catalog, runtime.snapshot());
        assertTrue(restored.movement().isWalkable(GATE));
    }

    @Test void closeRejectsAnNpcOnAnyGroupTileAndOnceCanRetryAfterItLeaves() {
        var second = t(3, 4);
        var group = new DynamicObstacles.Group("gate", List.of(GATE, second), FLAG, false);
        var close = interaction("close", List.of(new SetObstacle("gate", true)));
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("npc", t(4, 4)), REGIONS, List.of(close),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of(), List.of(group));
        var catalog = new EventCatalog(Map.of("a", a));
        var saved = new RuntimeCoordinator.Snapshot("a",
            Map.of(EventMap.PLAYER_ID, t(2, 3), "npc", second),
            Map.of(EventMap.PLAYER_ID, RIGHT, "npc", UP), Map.of(FLAG, true), Set.of(), Set.of());
        var runtime = RuntimeCoordinator.restore(catalog, saved);
        runtime.advanceFrame(0, INTERACT);
        assertTrue(runtime.progress().flag(FLAG));
        assertTrue(runtime.movement().isWalkable(GATE));
        assertTrue(runtime.movement().isWalkable(second));
        assertTrue(runtime.progress().completedOnce().isEmpty());
        assertTrue(runtime.history().stream().anyMatch(trace -> "SET_OBSTACLE".equals(trace.actionType())
            && trace.outcome() == EventScheduler.Outcome.FAILED && trace.detail().contains("OCCUPIED")));

        runtime.advanceFrame(1, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", UP))));
        assertEquals(t(3, 5), runtime.movement().position("npc"));
        runtime.advanceFrame(0, INTERACT);
        assertFalse(runtime.progress().flag(FLAG));
        assertFalse(runtime.movement().isWalkable(GATE));
        assertFalse(runtime.movement().isWalkable(second));
        assertTrue(runtime.progress().completedOnce().contains(new GameProgress.EventKey("a", "close")));
    }

    @Test void defaultOpenPolarityUsesExplicitStateAndPersistsAcrossReload() {
        var group = new DynamicObstacles.Group("gate", List.of(GATE), FLAG, true);
        // Region interaction queues all candidates; use two separate control regions.
        // The opening control is a solid wall switch so facing it cannot enter its tile.
        var collision = new CollisionMap(new TileMap(8, 8, 32), Set.of(t(7, 7), t(1, 3)));
        var regions = Map.of("gate", GridRegion.tile("gate", GATE), "switch", GridRegion.tile("switch", t(1, 3)));
        var a = new EventMap("a", collision, t(0, 0), Map.of(), regions,
            List.of(toggleEvent("close", "gate", true, false), toggleEvent("open", "switch", false, true)),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of(), List.of(group));
        var catalog = catalog(a, map("b", List.of(), List.of()));
        var runtime = restored(catalog, "a", t(2, 3), Map.of());
        assertTrue(runtime.movement().isWalkable(GATE));
        runtime.advanceFrame(0, INTERACT);
        assertFalse(runtime.movement().isWalkable(GATE));
        assertTrue(runtime.progress().flag(FLAG));
        runtime = RuntimeCoordinator.restore(catalog, runtime.snapshot());
        runtime.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        runtime.advanceFrame(0, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        assertEquals(t(2, 3), runtime.movement().position(EventMap.PLAYER_ID));
        assertEquals(LEFT, runtime.facing(EventMap.PLAYER_ID));
        runtime.advanceFrame(0, INTERACT);
        assertTrue(runtime.movement().isWalkable(GATE));
        assertFalse(runtime.progress().flag(FLAG));
        runtime.resetMap("b", t(0, 0));
        runtime.resetMap("a", t(0, 0));
        assertTrue(runtime.movement().isWalkable(GATE));
    }

    @Test void prospectiveFlagRejectionDoesNotPublishOrConsumeOnce() {
        var a = map("a", List.of(group(FLAG, GATE)),
            List.of(interaction("open", List.of(new SetObstacle("gate", false)))));
        var catalog = new EventCatalog(Map.of("a", a));
        var saved = new RuntimeCoordinator.Snapshot("a", Map.of(EventMap.PLAYER_ID, t(2, 3)),
            Map.of(EventMap.PLAYER_ID, RIGHT), Map.of(), Set.of(), Set.of());
        var runtime = RuntimeCoordinator.restore(catalog, saved, () -> null, flags -> {
            throw new IllegalStateException("test rejects prospective state");
        });
        runtime.advanceFrame(0, INTERACT);
        assertEquals(saved, runtime.snapshot());
        assertFalse(runtime.movement().isWalkable(GATE));
        assertTrue(runtime.history().stream().anyMatch(trace -> "SET_OBSTACLE".equals(trace.actionType())
            && trace.outcome() == EventScheduler.Outcome.FAILED));
    }

    @Test void dedicatedActionRequiresLocalGroupAndExclusiveTerminalPlayerAllEvent() {
        var action = new SetObstacle("gate", false);
        assertThrows(IllegalArgumentException.class, () -> new SetObstacle(" ", false));
        assertThrows(IllegalArgumentException.class, () -> interaction("bad", List.of(action, new Wait(0))));
        assertThrows(IllegalArgumentException.class, () -> interaction("bad", List.of(new SetFlag("unrelated", true), action)));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad",
            List.of(new RegionInteraction("gate")), List.of(), List.of(action), Eligibility.PLAYER,
            Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS));
        assertThrows(IllegalArgumentException.class, () -> new DialogueOption("bad", "Bad", List.of(action)));
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var b = map("b", List.of(), List.of(interaction("bad", List.of(action))));
        assertThrows(IllegalArgumentException.class, () -> catalog(a, b));
    }

    @Test void reservedFlagCannotBeJournalItemTaskOrMigrationState() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var catalog = new EventCatalog(Map.of("a", a));
        var views = Map.of("a", new ContentPack.MapView("A", Map.of()));
        var item = new StoryJournal.Item("item", "Item", StoryJournal.Kind.ITEM, FLAG, null);
        var task = new StoryJournal.Task("task", "Task", true, null, List.of(new StoryJournal.Step(FLAG, "Done")));
        for (var journal : List.of(new StoryJournal(List.of(item), List.of()),
                new StoryJournal(List.of(), List.of(task)),
                new StoryJournal(List.of(), List.of(), List.of(new StoryJournal.Migration("legacy", FLAG))),
                new StoryJournal(List.of(), List.of(), List.of(new StoryJournal.Migration(FLAG, "legacy"))))) {
            assertThrows(IllegalArgumentException.class,
                () -> new ChapterOneMapContent("Test", "Player", "a", catalog, views, journal));
        }
        assertDoesNotThrow(() -> new ChapterOneMapContent("Test", "Player", "a", catalog, views));
    }

    @Test void closeWaitsForAcceptedNpcStepAndRejectsItsSettledOccupancy() {
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("npc", t(3, 2)), REGIONS,
            List.of(interaction("close", List.of(new SetObstacle("gate", true)))),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of(), List.of(group(FLAG, GATE)));
        var catalog = new EventCatalog(Map.of("a", a));
        var saved = new RuntimeCoordinator.Snapshot("a",
            Map.of(EventMap.PLAYER_ID, t(2, 3), "npc", t(3, 2)),
            Map.of(EventMap.PLAYER_ID, RIGHT, "npc", UP), Map.of(FLAG, true), Set.of(), Set.of());
        var runtime = RuntimeCoordinator.restore(catalog, saved);
        runtime.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", UP))));
        assertTrue(runtime.movement().reservations().containsKey(GATE));
        runtime.advanceFrame(0, INTERACT);
        assertNotNull(runtime.activeEvent());
        assertTrue(runtime.progress().flag(FLAG));
        runtime.advanceFrame(1, RuntimeCoordinator.Input.NONE);
        assertEquals(GATE, runtime.movement().position("npc"));
        assertTrue(runtime.movement().reservations().isEmpty());
        assertTrue(runtime.progress().flag(FLAG));
        assertTrue(runtime.history().stream().anyMatch(trace -> "SET_OBSTACLE".equals(trace.actionType())
            && trace.outcome() == EventScheduler.Outcome.FAILED));
        assertTrue(runtime.progress().completedOnce().isEmpty());
    }
}
