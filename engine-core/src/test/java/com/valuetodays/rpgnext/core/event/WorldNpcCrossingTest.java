package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.item.Inventory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class WorldNpcCrossingTest {
    @TempDir Path directory;
    private static final String ID = "char_zz";
    private static final RuntimeCoordinator.Input NONE = RuntimeCoordinator.Input.NONE;
    private static final RuntimeCoordinator.Input INTERACT = new RuntimeCoordinator.Input(null, null, true, false, List.of());

    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static final WorldNpc.Crossing OUT = new WorldNpc.Crossing("a", t(3, 2), "b", t(4, 2), UP);
    private static final WorldNpc.Crossing BACK = new WorldNpc.Crossing("b", t(4, 2), "a", t(3, 2), LEFT);

    private static NpcRoutine journey(WorldNpc.Crossing crossing) {
        return new NpcRoutine(List.of(new NpcRoutine.Wait(.25), new NpcRoutine.Cross(crossing)));
    }

    private static EventDefinition scene(String id, String region, List<Action> actions) {
        return new EventDefinition(id, List.of(new RegionInteraction(region)), List.of(), actions,
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
    }

    private static EventMap map(String id, String slot, boolean home, NpcRoutine routine, List<EventDefinition> scenes) {
        String dest = id.equals("a") ? "b" : "a";
        var events = new java.util.ArrayList<>(scenes);
        events.add(new EventDefinition("exit", List.of(new PositionTrigger(Transition.ENTER, "door")), List.of(),
            List.of(new TransferMap(dest, t(1, 1))), Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS));
        events.add(new EventDefinition("incidental", List.of(new PositionTrigger(Transition.ENTER, "npcDoor")), List.of(),
            List.of(new SetFlag("incidental", true)), Eligibility.ALL, Repeat.ONCE, 0, LockScope.NONE));
        return new EventMap(id, new CollisionMap(new TileMap(8, 8, 32), Set.of()), t(1, 1),
            Map.of(slot, t(2, 2)), Map.of("door", GridRegion.tile("door", t(2, 1)),
                "npcDoor", GridRegion.tile("npcDoor", id.equals("a") ? t(3, 2) : t(4, 2)),
                "talk", GridRegion.tile("talk", t(1, 0)), "blocked", new GridRegion("blocked", Set.of(t(3, 1), t(4, 1)))),
            events, Map.of(), Set.of(), routine == null ? Map.of() : Map.of(slot, routine),
            Set.of(), Map.of(slot, new WorldNpc.Slot(ID, home)));
    }

    private static EventCatalog catalog(NpcRoutine a, NpcRoutine b, List<EventDefinition> scenes) {
        return new EventCatalog(Map.of("a", map("a", "worker", true, a, scenes),
            "b", map("b", "visitor", false, b, List.of())));
    }

    private static RuntimeCoordinator runtime(EventCatalog catalog) {
        var r = new RuntimeCoordinator(catalog, "a");
        r.setConfig(new MovementConfig(.25));
        return r;
    }

    private RuntimeCoordinator restore(EventCatalog catalog, RuntimeCoordinator r) throws Exception {
        var save = new GameSave(r.snapshot(), Map.of("char_a", new GameSave.Person(0, Attributes.ZERO, 1, 0,
            Set.of(), Map.of())), new Inventory(Map.of()), 0);
        var path = directory.resolve("crossing.sav");
        SaveFile.write(path, save);
        assertEquals(save, SaveFile.read(path));
        var restored = RuntimeCoordinator.restore(catalog, SaveFile.read(path).world());
        restored.setConfig(new MovementConfig(.25));
        return restored;
    }


    private static EventDefinition guardedScene(CommitFlags transition) {
        return new EventDefinition("guarded", List.of(new RegionInteraction("talk")), List.of(),
            List.of(new WalkTo("worker", List.of(OUT.exit()), 1), new CrossNpc(ID, OUT, transition)),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
    }

    private static EventDefinition guardedDialogueScene(CommitFlags transition) {
        return new EventDefinition("guarded", List.of(new RegionInteraction("talk")), List.of(),
            List.of(new WalkTo("worker", List.of(OUT.exit()), 1), new CrossNpc(ID, OUT, transition, true),
                new Say("A", "First private line"), new Wait(.25), new Say("B", "Second private line")),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
    }

    @Test void guardedDeparturePrecedesPrivateDialogueAndLocksUntilFreshConfirmations() throws Exception {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var catalog = catalog(null, null, List.of(guardedDialogueScene(transition)));
        var r = runtime(catalog);
        var key = new GameProgress.EventKey("a", "guarded");
        r.advanceFrame(.375, INTERACT);
        assertEquals("First private line", r.dialogue().text());
        assertTrue(r.progress().flag("done"));
        assertFalse(r.movement().positions().containsKey("worker"));
        assertEquals("a", r.map().id());
        assertEquals(t(1, 1), r.movement().position("player"));
        assertTrue(r.locked("player"));
        assertFalse(r.canSnapshot());
        assertFalse(r.progress().completedOnce().contains(key));
        var trace = r.history();
        int crossed = -1;
        int firstLine = -1;
        for (int i = 0; i < trace.size(); i++) {
            if ("NPC_CROSS_COMMIT".equals(trace.get(i).actionType())
                && trace.get(i).outcome() == EventScheduler.Outcome.SUCCESS) {
                crossed = i;
            }
            if ("SAY".equals(trace.get(i).actionType()) && firstLine == -1) {
                firstLine = i;
            }
        }
        assertTrue(crossed >= 0 && firstLine > crossed);
        r.advanceFrame(.5, new RuntimeCoordinator.Input(RIGHT, RIGHT, false, false, List.of(), true));
        assertEquals("First private line", r.dialogue().text());
        assertEquals(t(1, 1), r.movement().position("player"));
        var confirm = new RuntimeCoordinator.Input(null, null, false, true, List.of());
        r.advanceFrame(.25, confirm);
        assertEquals("Second private line", r.dialogue().text());
        assertFalse(r.canSnapshot());
        r.advanceFrame(0, NONE);
        assertEquals("Second private line", r.dialogue().text());
        r.advanceFrame(0, confirm);
        assertNull(r.dialogue());
        assertTrue(r.progress().completedOnce().contains(key));
        assertTrue(r.canSnapshot());
        r = restore(catalog, r);
        assertEquals(new WorldNpc.State("b", OUT.arrival(), UP, NpcRoutine.CursorState.START),
            r.snapshot().worldNpcs().get(ID));
        assertTrue(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().contains(key));
        r.advanceFrame(0, INTERACT);
        assertNull(r.dialogue());
    }

    @Test void guardedDialogueNeverStartsOnRejectedDepartureAndRetriesAfterRestore() throws Exception {
        var transition = new CommitFlags(Map.of("incidental", true, "done", false), Map.of("done", true));
        var catalog = catalog(null, null, List.of(guardedDialogueScene(transition)));
        var r = runtime(catalog);
        r.advanceFrame(.375, INTERACT);
        assertNull(r.dialogue());
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertEquals(OUT.exit(), r.movement().position("worker"));
        assertTrue(r.history().stream().noneMatch(trace -> "SAY".equals(trace.actionType())));
        r = restore(catalog, r);
        r.progress().setFlag("incidental", true);
        r.advanceFrame(.375, INTERACT);
        assertEquals("First private line", r.dialogue().text());
        assertFalse(r.movement().positions().containsKey("worker"));
        assertTrue(r.progress().flag("done"));
    }

    @Test void guardedDialogueDoesNotStartWhileRemoteArrivalIsOccupied() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var a = map("a", "worker", true, null, List.of(guardedDialogueScene(transition)));
        var original = map("b", "visitor", false, null, List.of());
        var b = new EventMap("b", original.collision(), original.defaultSpawn(),
            Map.of("visitor", t(2, 2), "blocker", t(5, 2)), original.regions(), original.events(),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("visitor", new WorldNpc.Slot(ID, false),
                "blocker", new WorldNpc.Slot("char_zy", true)));
        var r = runtime(new EventCatalog(Map.of("a", a, "b", b)));
        r.resetMap("b", t(1, 1));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("blocker", LEFT))));
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.375, INTERACT);
        assertNull(r.dialogue());
        assertFalse(r.progress().flag("done"));
        assertFalse(r.progress().completedOnce().contains(new GameProgress.EventKey("a", "guarded")));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(OUT.arrival(), r.snapshot().worldNpcs().get("char_zy").tile());
        r.resetMap("b", t(1, 1));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("blocker", RIGHT))));
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.375, INTERACT);
        assertEquals("First private line", r.dialogue().text());
        assertTrue(r.progress().flag("done"));
        assertFalse(r.movement().positions().containsKey("worker"));
    }

    @Test void guardedDialogueTailRejectsUnsafeOrImplicitContinuation() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var cross = new CrossNpc(ID, OUT, transition, true);
        var line = new Say("A", "Private line");
        assertThrows(IllegalArgumentException.class, () -> new CrossNpc(ID, OUT, null, true));
        assertThrows(IllegalArgumentException.class, () -> scene("repeat", "talk", List.of(cross, line)));
        for (Action unsafe : List.of(new ConfirmChoice("Continue?"), new SetFlag("other", true),
            new FaceActor("player", LEFT), new Say("A", "Gaze", null, null, List.of("player", "worker")),
            new CrossNpc(ID, BACK), new TransferMap("b", t(1, 1)))) {
            assertThrows(IllegalArgumentException.class, () -> new EventDefinition("unsafe",
                List.of(new RegionInteraction("talk")), List.of(), List.of(cross, line, unsafe),
                Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
        }
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("empty",
            List.of(new RegionInteraction("talk")), List.of(), List.of(cross, new Wait(.25)),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
    }

    @Test void guardedSceneTailFacesRemainingActorOnlyAfterDeparture() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var event = new EventDefinition("guarded", List.of(new RegionInteraction("talk")), List.of(),
            List.of(new WalkTo("worker", List.of(OUT.exit()), 1), new CrossNpc(ID, OUT, transition, true, true),
                new FaceActor("player", LEFT), new Say("A", "Private")),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        var r = runtime(catalog(null, null, List.of(event)));
        r.advanceFrame(.375, INTERACT);
        assertEquals("Private", r.dialogue().text());
        assertEquals(LEFT, r.facing("player"));
        assertFalse(r.movement().positions().containsKey("worker"));
        assertTrue(r.progress().flag("done"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.canSnapshot());
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertTrue(r.progress().completedOnce().contains(new GameProgress.EventKey("a", "guarded")));
    }

    @Test void guardedSceneTailRejectsDepartureActorOrUnpreparedScopeBeforePublishing() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        for (var tail : List.<List<Action>>of(
            List.of(new FaceActor("worker", LEFT), new Say("A", "Private")),
            List.of(new Say("A", "Private"), new RestoreMapLeader("scope")))) {
            var actions = new java.util.ArrayList<Action>();
            actions.add(new WalkTo("worker", List.of(OUT.exit()), 1));
            actions.add(new CrossNpc(ID, OUT, transition, true, true));
            actions.addAll(tail);
            var event = new EventDefinition("guarded", List.of(new RegionInteraction("talk")), List.of(), actions,
                Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
            var r = runtime(catalog(null, null, List.of(event)));
            r.advanceFrame(.375, INTERACT);
            assertNull(r.dialogue());
            assertFalse(r.progress().flag("done"));
            assertTrue(r.progress().completedOnce().isEmpty());
            assertEquals(OUT.exit(), r.movement().position("worker"));
            assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
            assertTrue(r.history().stream().noneMatch(trace -> "SAY".equals(trace.actionType())));
        }
    }

    @Test void guardedSceneTailRejectsActionsAfterCleanupAndRequiresExplicitOptIn() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var cross = new CrossNpc(ID, OUT, transition, true, true);
        assertThrows(IllegalArgumentException.class, () -> new CrossNpc(ID, OUT, transition, false, true));
        for (var tail : List.<List<Action>>of(
            List.of(new Say("A", "Private"), new RestoreMapLeader("scope"), new DespawnActor("worker")),
            List.of(new Say("A", "Private"), new DespawnActor("worker"), new FaceActor("player", LEFT)),
            List.of(new Say("A", "Private"), new ConfirmChoice("Continue?")),
            List.of(new Say("A", "Gaze", null, null, List.of("player", "worker"))),
            List.of(new Say("A", "Private"), new SetMapLeader("scope", "char_a")))) {
            var actions = new java.util.ArrayList<Action>();
            actions.add(cross);
            actions.addAll(tail);
            assertThrows(IllegalArgumentException.class, () -> new EventDefinition("invalid",
                List.of(new RegionInteraction("talk")), List.of(), actions,
                Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
        }
    }

    @Test void separateLegacyCrossThenCommitDemonstratesWhyGuardedDepartureIsNeeded() {
        var transition = new CommitFlags(Map.of("ready", true, "done", false), Map.of("done", true));
        var separate = scene("legacy", "talk", List.of(new WalkTo("worker", List.of(OUT.exit()), 1),
            new CrossNpc(ID, OUT), transition));
        var r = runtime(catalog(null, null, List.of(separate)));
        r.advanceFrame(.375, INTERACT);
        // Legacy scene actions are intentionally independent; a rejected later guard cannot undo them.
        assertFalse(r.progress().flag("done"));
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertFalse(r.movement().positions().containsKey("worker"));
    }

    @Test void guardedDepartureRejectsMismatchedFlagAndCanRetryAfterDisk() throws Exception {
        var transition = new CommitFlags(Map.of("incidental", true, "done", false), Map.of("done", true));
        var catalog = catalog(null, null, List.of(guardedScene(transition)));
        var r = runtime(catalog);
        var key = new GameProgress.EventKey("a", "guarded");
        r.advanceFrame(.375, INTERACT);
        assertFalse(r.progress().flag("done"));
        assertFalse(r.progress().completedOnce().contains(key));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(OUT.exit(), r.movement().position("worker"));
        assertEquals(t(1, 1), r.movement().position("player"));
        assertTrue(r.history().stream().anyMatch(trace -> "NPC_CROSS_COMMIT".equals(trace.actionType())
            && trace.outcome() == EventScheduler.Outcome.FAILED));
        r = restore(catalog, r);
        r.progress().setFlag("incidental", true);
        assertTrue(r.progress().flag("incidental"));
        r.advanceFrame(.375, INTERACT);
        assertTrue(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().contains(key));
        assertFalse(r.movement().positions().containsKey("worker"));
        assertEquals(new WorldNpc.State("b", OUT.arrival(), UP, NpcRoutine.CursorState.START),
            r.snapshot().worldNpcs().get(ID));
        r = restore(catalog, r);
        assertTrue(r.progress().flag("done"));
        assertTrue(r.progress().flag("incidental"));
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals("a", r.map().id());
    }

    @Test void guardedDepartureRejectsProspectiveSessionStateBeforeRemovingNpc() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var catalog = catalog(null, null, List.of(guardedScene(transition)));
        var reject = new java.util.concurrent.atomic.AtomicBoolean(true);
        var r = new RuntimeCoordinator(catalog, "a", (destination, spawn) -> {}, () -> null, flags -> {
            if (reject.get() && flags.getOrDefault("done", false)) {
                throw new IllegalStateException("prospective state rejected");
            }
        });
        r.setConfig(new MovementConfig(.25));
        r.advanceFrame(.375, INTERACT);
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertEquals(OUT.exit(), r.movement().position("worker"));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        reject.set(false);
        r.advanceFrame(.375, INTERACT);
        assertTrue(r.progress().flag("done"));
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertFalse(r.movement().positions().containsKey("worker"));
    }

    @Test void guardedDepartureDoesNotCommitFlagsWhenRemoteArrivalIsOccupied() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var a = map("a", "worker", true, null, List.of(guardedScene(transition)));
        var original = map("b", "visitor", false, null, List.of());
        var b = new EventMap("b", original.collision(), original.defaultSpawn(),
            Map.of("visitor", t(2, 2), "blocker", t(5, 2)), original.regions(), original.events(),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("visitor", new WorldNpc.Slot(ID, false),
                "blocker", new WorldNpc.Slot("char_zy", true)));
        var r = runtime(new EventCatalog(Map.of("a", a, "b", b)));
        r.resetMap("b", t(1, 1));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("blocker", LEFT))));
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.375, INTERACT);
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().contains(new GameProgress.EventKey("b", "incidental")));
        assertFalse(r.progress().completedOnce().contains(new GameProgress.EventKey("a", "guarded")));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(OUT.exit(), r.movement().position("worker"));
        assertEquals(OUT.arrival(), r.snapshot().worldNpcs().get("char_zy").tile());
        r.resetMap("b", t(1, 1));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("blocker", RIGHT))));
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.375, INTERACT);
        assertTrue(r.progress().flag("done"));
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(OUT.arrival(), r.snapshot().worldNpcs().get(ID).tile());
    }

    @Test void guardedCrossingIsTerminalSourceOnlyAndExposesWrittenFlags() {
        var transition = new CommitFlags(Map.of("done", false), Map.of("done", true));
        var cross = new CrossNpc(ID, OUT, transition);
        assertEquals(Set.of("done"), writtenFlags(cross));
        assertEquals(transition, guardedTransition(cross));
        assertTrue(writtenFlags(new CrossNpc(ID, OUT)).isEmpty());
        assertThrows(IllegalArgumentException.class,
            () -> scene("nonterminal", "talk", List.of(cross, new Wait(.25))));
        assertThrows(IllegalArgumentException.class,
            () -> scene("mixed", "talk", List.of(new SetFlag("other", true), cross)));
        var arriving = scene("arrival", "talk", List.of(new CrossNpc(ID, BACK, transition)));
        assertThrows(IllegalArgumentException.class, () -> catalog(null, null, List.of(arriving)));
    }

    @Test void routineWalksThenCrossesWithoutPlayerTransferOrIncidentalTriggerAndReturnsAfterDisk() throws Exception {
        var catalog = catalog(journey(OUT), journey(BACK), List.of());
        var r = runtime(catalog);
        r.advanceFrame(.375, NONE);
        assertEquals("worker", r.movement().reservedBy(t(3, 2)));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.25, NONE);
        assertEquals("a", r.map().id());
        assertEquals(t(1, 1), r.movement().position("player"));
        assertFalse(r.movement().positions().containsKey("worker"));
        assertEquals(new WorldNpc.State("b", t(4, 2), UP, NpcRoutine.CursorState.START),
            r.snapshot().worldNpcs().get(ID));
        assertFalse(r.progress().flags().containsKey("incidental"));
        r.advanceFrame(3, NONE);
        r = restore(catalog, r);
        r.advanceFrame(0, NONE);
        r.advanceFrame(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals("b", r.map().id());
        assertEquals(t(4, 2), r.movement().position("visitor"));
        assertEquals(UP, r.facing("visitor"));
        r.advanceFrame(.375, NONE);
        assertFalse(r.movement().positions().containsKey("visitor"));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        r.advanceFrame(0, NONE);
        r.advanceFrame(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals("a", r.map().id());
        assertEquals(t(3, 2), r.movement().position("worker"));
        assertEquals(LEFT, r.facing("worker"));
    }

    @Test void sourceExitBlockedWaitsAndRetriesWithoutPushingPlayer() throws Exception {
        var catalog = catalog(journey(OUT), null, List.of());
        var r = runtime(catalog);
        r.resetMap("a", t(3, 2));
        r.advanceFrame(.375, NONE);
        assertEquals(t(2, 2), r.movement().position("worker"));
        assertEquals(t(3, 2), r.movement().position("player"));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        r = restore(catalog, r);
        r.advanceFrame(0, NONE);
        r.advanceFrame(.25, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        r.advanceFrame(.75, NONE);
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(t(3, 3), r.movement().position("player"));
    }

    @Test void sceneWalksDepartsAndReturnsWithinSameLockedEvent() {
        var actions = List.<Action>of(new WalkTo("worker", List.of(OUT.exit()), 1),
            new FocusCamera("worker"), new CrossNpc(ID, OUT), new Wait(.5), new CrossNpc(ID, BACK),
            new WalkTo("worker", List.of(t(4, 2)), 1), new SetFlag("done", true));
        var r = runtime(catalog(null, null, List.of(scene("scene", "talk", actions))));
        r.advanceFrame(.375, INTERACT);
        assertFalse(r.movement().positions().containsKey("worker"));
        assertEquals("a", r.map().id());
        assertFalse(r.canSnapshot());
        r.advanceFrame(.75, NONE);
        assertEquals(t(4, 2), r.movement().position("worker"));
        assertTrue(r.progress().flags().get("done"));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        assertFalse(r.progress().flags().containsKey("incidental"));
    }

    @Test void blockedSceneArrivalFailsWithoutLosingRemoteNpcAndRetrySucceeds() throws Exception {
        var depart = scene("depart", "talk", List.of(new WalkTo("worker", List.of(OUT.exit()), 1), new CrossNpc(ID, OUT)));
        var back = scene("back", "blocked", List.of(new CrossNpc(ID, BACK), new SetFlag("returned", true)));
        var catalog = catalog(null, null, List.of(depart, back));
        var r = runtime(catalog);
        r.advanceFrame(.375, INTERACT);
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        r.resetMap("a", BACK.arrival());
        r.advanceFrame(0, INTERACT);
        assertFalse(r.progress().flags().containsKey("returned"));
        assertEquals(t(3, 2), r.movement().position("player"));
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        r = restore(catalog, r);
        r.resetMap("a", t(4, 2));
        r.advanceFrame(0, INTERACT);
        assertTrue(r.progress().flags().get("returned"));
        assertEquals(t(3, 2), r.movement().position("worker"));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
    }

    @Test void committedRemoteOccupantBlocksRoutineUntilItMovesAway() throws Exception {
        var a = map("a", "worker", true, journey(OUT), List.of());
        var original = map("b", "visitor", false, null, List.of());
        var b = new EventMap("b", original.collision(), original.defaultSpawn(),
            Map.of("visitor", t(2, 2), "blocker", t(5, 2)), original.regions(), original.events(),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("visitor", new WorldNpc.Slot(ID, false),
                "blocker", new WorldNpc.Slot("char_zy", true)));
        var catalog = new EventCatalog(Map.of("a", a, "b", b));
        var r = runtime(catalog);
        r.resetMap("b", t(1, 1));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("blocker", LEFT))));
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.625, NONE);
        assertEquals(t(3, 2), r.movement().position("worker"));
        var saved = r.snapshot();
        assertEquals("a", saved.worldNpcs().get(ID).mapId());
        assertEquals(t(4, 2), saved.worldNpcs().get("char_zy").tile());
        r = restore(catalog, r);
        r.resetMap("b", t(1, 1));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("blocker", RIGHT))));
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.375, NONE);
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(t(5, 2), r.snapshot().worldNpcs().get("char_zy").tile());
    }

    @Test void cancellationBeforeDepartureDoesNotMoveAndAfterDepartureDoesNotDuplicate() {
        var actions = List.<Action>of(new ConfirmChoice("leave?"),
            new WalkTo("worker", List.of(OUT.exit()), 1), new CrossNpc(ID, OUT),
            new ConfirmChoice("return?"), new CrossNpc(ID, BACK));
        var r = runtime(catalog(null, null, List.of(scene("scene", "talk", actions))));
        var cancel = new RuntimeCoordinator.Input(null, null, false, false, List.of(), true);
        r.advanceFrame(0, INTERACT);
        r.advanceFrame(0, cancel);
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        r.advanceFrame(0, INTERACT);
        r.advanceFrame(.375, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertFalse(r.movement().positions().containsKey("worker"));
        r.advanceFrame(0, cancel);
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        assertFalse(r.movement().positions().containsKey("worker"));
    }

    private static NpcRoutine remoteReturn(double seconds) {
        return new NpcRoutine(List.of(new NpcRoutine.Wait(seconds), new NpcRoutine.Cross(BACK, true)));
    }

    @Test void remoteReturnUsesSharedLogicalTimeAndIsFramePartitionIndependent() {
        var catalog = catalog(journey(OUT), remoteReturn(1), List.of());
        var whole = runtime(catalog);
        var split = runtime(catalog);
        whole.advanceFrame(1.625, NONE);
        for (int i = 0; i < 13; i++) {
            split.advanceFrame(.125, NONE);
        }
        assertEquals(whole.snapshot(), split.snapshot());
        assertEquals("a", whole.map().id());
        assertEquals(t(1, 1), whole.movement().position("player"));
        assertEquals(t(3, 2), whole.movement().position("worker"));
        assertEquals(LEFT, whole.facing("worker"));
        assertFalse(whole.progress().flags().containsKey("incidental"));
        // After returning the actor is not scene-locked; it can start the next trip.
        whole.advanceFrame(.25, NONE);
        assertEquals("b", whole.snapshot().worldNpcs().get(ID).mapId());
    }

    @Test void remoteWaitSurvivesDiskAndSceneCancellationWithoutCountingPausedTime() throws Exception {
        var pause = scene("pause", "talk", List.of(new ConfirmChoice("pause?")));
        var catalog = catalog(journey(OUT), remoteReturn(1), List.of(pause));
        var r = runtime(catalog);
        r.advanceFrame(.625, NONE);
        var remote = r.snapshot().worldNpcs().get(ID);
        assertEquals("b", remote.mapId());
        assertEquals(new NpcRoutine.CursorState(1, .875), remote.cursor());
        r = restore(catalog, r);
        r.advanceFrame(5, INTERACT);
        assertFalse(r.canSnapshot());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(remote, r.snapshot().worldNpcs().get(ID));
        r.advanceFrame(1, NONE);
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        assertEquals(t(3, 2), r.movement().position("worker"));
    }

    @Test void remoteReturnWaitsOnOccupiedOrReservedArrivalThenRestoresAndRetries() throws Exception {
        var depart = scene("depart", "talk", List.of(new WalkTo("worker", List.of(OUT.exit()), 1),
            new CrossNpc(ID, OUT)));
        var catalog = catalog(null, remoteReturn(1), List.of(depart));
        var r = runtime(catalog);
        r.advanceFrame(.375, INTERACT);
        // Reserve the return tile immediately before the remote wait expires.
        r.resetMap("a", t(3, 3));
        r.advanceFrame(.75, NONE);
        r.advanceFrame(.25, new RuntimeCoordinator.Input(DOWN, null, false, false, List.of()));
        assertEquals(t(3, 2), r.movement().position("player"));
        assertFalse(r.movement().positions().containsKey("worker"));
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        r.advanceFrame(.5, NONE);
        r = restore(catalog, r);
        r.advanceFrame(0, NONE);
        assertEquals("b", r.snapshot().worldNpcs().get(ID).mapId());
        r.advanceFrame(.25, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        r.advanceFrame(.5, NONE);
        assertEquals(t(3, 2), r.movement().position("worker"));
        assertEquals(t(3, 3), r.movement().position("player"));
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
    }

    @Test void visitingSourceResumesSameCursorAndUnrelatedMapFreezesReturn() {
        var a = map("a", "worker", true, journey(OUT), List.of());
        var b = map("b", "visitor", false, remoteReturn(1), List.of());
        var c = new EventMap("c", new CollisionMap(new TileMap(8, 8, 32), Set.of()),
            t(1, 1), Map.of(), Map.of(), List.of());
        var catalog = new EventCatalog(Map.of("a", a, "b", b, "c", c));
        var r = runtime(catalog);
        r.advanceFrame(.625, NONE);
        var remote = r.snapshot().worldNpcs().get(ID);
        r.resetMap("c", t(1, 1));
        r.advanceFrame(5, NONE);
        assertEquals(remote, r.snapshot().worldNpcs().get(ID));
        r.resetMap("b", t(1, 1));
        assertEquals(t(4, 2), r.movement().position("visitor"));
        r.advanceFrame(.375, NONE);
        assertEquals(new NpcRoutine.CursorState(1, .5), r.snapshot().worldNpcs().get(ID).cursor());
        r.resetMap("a", t(1, 1));
        r.advanceFrame(.625, NONE);
        assertEquals(t(3, 2), r.movement().position("worker"));
    }

    @Test void remoteReturnNeverMovesFromWrongSourceTileAndRefusesUnboundedConfiguration() {
        var alternate = new WorldNpc.Crossing("a", OUT.exit(), "b", t(5, 2), UP);
        var r = runtime(catalog(journey(alternate), remoteReturn(1), List.of()));
        r.advanceFrame(5, NONE);
        assertEquals(new WorldNpc.State("b", t(5, 2), UP, NpcRoutine.CursorState.START),
            r.snapshot().worldNpcs().get(ID));
        assertFalse(r.movement().positions().containsKey("worker"));
        r.resetMap("b", t(1, 1));
        r.advanceFrame(1.5, NONE);
        assertEquals("a", r.snapshot().worldNpcs().get(ID).mapId());
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine(List.of(new NpcRoutine.Wait(.25),
            new NpcRoutine.Face(UP), new NpcRoutine.Cross(BACK, true))));
        assertThrows(IllegalArgumentException.class, () -> NpcRoutine.validateCursor(remoteReturn(1),
            new NpcRoutine.CursorState(1, 2)));
    }

    @Test void refusesWrongMapSlotProtectedDoorAndNonterminalCrossing() {
        assertThrows(IllegalArgumentException.class, () -> catalog(journey(new WorldNpc.Crossing(
            "b", t(3, 2), "a", t(4, 2), DOWN)), null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> catalog(journey(new WorldNpc.Crossing(
            "a", t(2, 1), "b", t(4, 2), DOWN)), null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> catalog(journey(new WorldNpc.Crossing(
            "a", t(3, 2), "missing", t(4, 2), DOWN)), null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine(List.of(new NpcRoutine.Cross(OUT),
            new NpcRoutine.Wait(.25))));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("invalid",
            List.of(new RegionInteraction("talk")), List.of(), List.of(new CrossNpc(ID, OUT))));
    }
}
