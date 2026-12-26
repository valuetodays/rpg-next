package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.MovementState;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.MovementResult.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static com.valuetodays.rpgnext.core.event.EventScheduler.*;
import static org.junit.jupiter.api.Assertions.*;

class RuntimeCoordinatorTest {
    private static TilePosition t(int x, int y) { return new TilePosition(x, y); }
    private static final RuntimeCoordinator.Input NONE = RuntimeCoordinator.Input.NONE;
    private static RuntimeCoordinator.Input held(com.valuetodays.rpgnext.core.GridMovement.Direction d) {
        return new RuntimeCoordinator.Input(null, d, false, false, List.of());
    }
    private static EventDefinition event(String id, String region, LockScope lock, Repeat repeat,
                                         Eligibility eligibility, Action... actions) {
        return new EventDefinition(id, List.of(new PositionTrigger(Transition.ENTER, region)),
            List.of(), List.of(actions), eligibility, repeat, 0, lock);
    }
    private static EventMap map(String id, EventDefinition... events) {
        return new EventMap(id, new CollisionMap(new TileMap(12, 8, 32), Set.of(t(0, 3))),
            t(0, 1), Map.of("npc", t(0, 4)), Map.of(
                "gate", GridRegion.tile("gate", t(1, 1)),
                "npcGate", GridRegion.tile("npcGate", t(1, 4)),
                "wall", GridRegion.tile("wall", t(0, 3))),
            List.of(events));
    }
    private static RuntimeCoordinator runtime(EventDefinition... events) {
        return new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", events))), "a");
    }
    private static List<String> completed(RuntimeCoordinator r) {
        return r.history().stream().filter(x -> x.state() == State.COMPLETED).map(Trace::eventId).toList();
    }
    private static List<String> messages(RuntimeCoordinator r) {
        return r.history().stream().filter(x -> "SHOW_MESSAGE".equals(x.actionType())
            && x.outcome() == Outcome.SUCCESS).map(Trace::detail).toList();
    }

    private static EventMap companionMap(TilePosition start, Set<TilePosition> walls, Map<String, TilePosition> anchors) {
        var scene = event("entrance", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new EnterCompanion("guest", List.of(t(4, 4)), LEFT, 1),
            new ConfirmChoice("Ready?"), new DespawnActor("guest"), new SetFlag("done", true));
        return new EventMap("a", new CollisionMap(new TileMap(7, 7, 32), walls),
            start, anchors, Map.of("gate", GridRegion.tile("gate", t(3, 3))),
            List.of(scene), Map.of(), Set.of("guest"));
    }

    @Test void companionEntersBesideActualLeaderFromFourDirectionsAndFacesBeforePrompt() {
        var identities = new SceneActorIdentities(Map.of("guest", "char_b"));
        var party = new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b", "char_c"));
        for (var approach : Map.of(RIGHT, t(2, 3), LEFT, t(4, 3), UP, t(3, 2), DOWN, t(3, 4)).entrySet()) {
            var catalog = new EventCatalog(Map.of("a", companionMap(approach.getValue(), Set.of(),
                Map.of("guest", t(5, 5)))));
            var leader = approach.getKey() == UP ? "char_c" : "char_a";
            var r = new RuntimeCoordinator(catalog, "a", (destination, spawn) -> {}, () -> party,
                flags -> {}, identities, () -> leader);
            r.advanceFrame(.2, held(approach.getKey()));
            assertEquals(t(3, 3), r.movement().position("player"));
            assertEquals(approach.getValue(), r.movement().position("guest"));
            assertEquals(Phase.MOVE_WAIT, r.activeEvent().phase());
            assertNull(r.choicePrompt());
            assertFalse(r.canSnapshot());
            for (int i = 0; i < 20 && r.choicePrompt() == null; i++) {
                var before = r.movement().position("guest");
                r.advanceFrame(.2, NONE);
                var after = r.movement().position("guest");
                assertTrue(Math.abs(before.x() - after.x()) + Math.abs(before.y() - after.y()) <= 1);
            }
            assertNotNull(r.choicePrompt());
            assertEquals(t(4, 4), r.movement().position("guest"));
            assertEquals(LEFT, r.facing("guest"));
            r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
            assertFalse(r.movement().positions().containsKey("guest"));
            assertTrue(r.canSnapshot());
            assertTrue(r.progress().completedOnce().isEmpty());
        }
    }

    @Test void companionMissingOrLeaderFailsClosedThenRetriesAndSavesAfterExit() {
        var catalog = new EventCatalog(Map.of("a", companionMap(t(2, 3), Set.of(),
            Map.of("guest", t(5, 5)))));
        var identities = new SceneActorIdentities(Map.of("guest", "char_b"));
        var party = new java.util.concurrent.atomic.AtomicReference<>(new EventMatcher.Resources(0, Map.of(), Set.of("char_a")));
        var leader = new java.util.concurrent.atomic.AtomicReference<>("char_a");
        var r = new RuntimeCoordinator(catalog, "a", (destination, spawn) -> {}, party::get,
            flags -> {}, identities, leader::get);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertTrue(r.canSnapshot());
        assertFalse(r.movement().positions().containsKey("guest"));
        party.set(new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b")));
        leader.set("char_b");
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertTrue(r.canSnapshot());
        assertFalse(r.movement().positions().containsKey("guest"));
        leader.set("char_a");
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        for (int i = 0; i < 20 && r.choicePrompt() == null; i++) {
            r.advanceFrame(.2, NONE);
        }
        assertNotNull(r.choicePrompt());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("done"));
        assertFalse(r.movement().positions().containsKey("guest"));
        assertTrue(r.movement().reservations().isEmpty());
        var saved = r.snapshot();
        assertEquals(saved, RuntimeCoordinator.restore(catalog, saved, party::get,
            flags -> {}, identities, leader::get).snapshot());
    }

    @Test void companionUnreachableGoalDoesNotPublishActorOrConsumeOnce() {
        var catalog = new EventCatalog(Map.of("a", companionMap(t(2, 3),
            Set.of(t(4, 3), t(3, 4), t(5, 4), t(4, 5)), Map.of("guest", t(5, 5)))));
        var r = new RuntimeCoordinator(catalog, "a", (destination, spawn) -> {},
            () -> new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b")),
            flags -> {}, new SceneActorIdentities(Map.of("guest", "char_b")), () -> "char_a");
        r.advanceFrame(.2, held(RIGHT));
        assertTrue(r.canSnapshot());
        assertFalse(r.movement().positions().containsKey("guest"));
        assertTrue(r.movement().reservations().isEmpty());
        assertTrue(r.progress().completedOnce().isEmpty());
        assertNull(r.choicePrompt());
    }

    @Test void walkToAvoidsOccupiedGoalAndRestoresNormalTimingAfterFastSteps() {
        var r = runtime(event("approach", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new WalkTo("npc", List.of(t(1, 1), t(1, 2)), 2),
            new Say("Name", "Line", null, null, List.of("player", "npc"))));
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(.1, r.movement().process("npc").durationSeconds(), 1e-9);
        assertFalse(r.canSnapshot());
        r.advanceFrame(.31, NONE);
        assertEquals(t(1, 2), r.movement().position("npc"));
        assertEquals(UP, r.facing("player"));
        assertEquals(DOWN, r.facing("npc"));
        assertEquals(MovementConfig.NORMAL, r.movement().config());
        assertEquals("Line", r.dialogue().text());
    }

    @Test void blockedWalkFailsWithoutMovingOrConsumingTheEvent() {
        var r = runtime(event("blocked", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new WalkTo("npc", List.of(t(1, 1)), 1), new SetFlag("done", true)));
        r.advanceFrame(.2, held(RIGHT));
        assertTrue(r.canSnapshot());
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertEquals(t(0, 4), r.movement().position("npc"));
        assertTrue(r.movement().reservations().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new MoveActor("npc", RIGHT, 1, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new WalkTo("npc", List.of(t(1, 2)), 5));
        assertThrows(IllegalArgumentException.class, () -> new Say("N", "T", null, null, List.of("npc", "npc")));
        assertThrows(IllegalArgumentException.class, () -> runtime(event("bad", "gate",
            LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER, new WalkTo("npc", List.of(t(0, 3)), 1))));
        assertThrows(IllegalArgumentException.class, () -> runtime(event("bad", "gate",
            LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new Say("N", "T", null, null, List.of("npc", "missing")))));
    }

    @Test void environmentCueTracksDelayMergeResetAndCancellationWithoutSaveState() {
        var weather = com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.RAIN;
        var light = com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.NIGHT;
        var base = new com.valuetodays.rpgnext.core.content.SceneEnvironment.State(
            com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR,
            com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.DAY, true);
        var group = new Parallel(List.of(new ParallelStep(.1, new EnvironmentCue(null, light, "night", null, false)),
            new ParallelStep(0, new Wait(.3))), false);
        var r = runtime(event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new EnvironmentCue(weather, null, null, "wind", false), group,
            new ConfirmChoice("continue"), new EnvironmentCue(null, null, null, null, true),
            new Wait(.1), new SetFlag("done", true)));
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(weather, base.apply(r.environmentCue()).weather());
        assertEquals(base.light(), base.apply(r.environmentCue()).light());
        r.advanceFrame(.1, NONE);
        var changed = base.apply(r.environmentCue());
        assertEquals(weather, changed.weather());
        assertEquals(light, changed.light());
        assertEquals("night", changed.music());
        assertEquals("wind", changed.ambience());
        r.advanceFrame(.2, NONE);
        assertNotNull(r.choicePrompt());
        assertFalse(r.canSnapshot());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertNull(r.environmentCue());
        assertTrue(r.canSnapshot());
        assertTrue(r.progress().completedOnce().isEmpty());

        var reset = runtime(event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new EnvironmentCue(weather, light, "night", "wind", false),
            new EnvironmentCue(null, null, null, null, true), new Wait(.1)));
        reset.advanceFrame(.2, held(RIGHT));
        assertNull(reset.environmentCue());
        reset.advanceFrame(.1, NONE);
        assertTrue(reset.canSnapshot());
        assertThrows(IllegalArgumentException.class, () -> new EnvironmentCue(null, null, null, null, false));
        assertThrows(IllegalArgumentException.class, () -> new EnvironmentCue(weather, null, null, null, true));
        assertThrows(IllegalArgumentException.class, () -> event("scene", "gate", LockScope.NONE,
            Repeat.ONCE, Eligibility.PLAYER, new EnvironmentCue(weather, null, null, null, false)));
    }

    @Test void skippedEnvironmentTrackAppliesFinalStateAndClearsOnExit() {
        var cue = new EnvironmentCue(null, null, "SILENT", "SILENT", false);
        var group = new Parallel(List.of(new ParallelStep(.5, cue), new ParallelStep(0, new Wait(1))), true);
        var r = runtime(event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            group, new Say("NPC", "continue")));
        r.advanceFrame(.2, held(RIGHT));
        assertNull(r.environmentCue());
        var confirm = new RuntimeCoordinator.Input(null, null, false, true, List.of());
        r.advanceFrame(0, confirm);
        assertEquals(cue, r.environmentCue());
        assertNotNull(r.dialogue());
        r.advanceFrame(0, confirm);
        assertNull(r.environmentCue());
        assertTrue(r.canSnapshot());
    }

    @Test void parallelMovementAndDelayedPresentationJoinOnLongestTrack() {
        var group = new Parallel(List.of(
            new ParallelStep(0, new MoveActor("npc", RIGHT, 2)),
            new ParallelStep(0, new MoveActor("player", RIGHT, 1)),
            new ParallelStep(.1, new PlayEffect("spark", "npc", null, false, .5)),
            new ParallelStep(.2, new PlaySound("bell")),
            new ParallelStep(0, new ScreenCue(ScreenCueKind.FADE_TO_BLACK, .25, .8))), false);
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            group, new SetFlag("done", true));
        var r = runtime(scene);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(Phase.PARALLEL_WAIT, r.activeEvent().phase());
        assertNull(r.sceneEffect());
        assertFalse(r.canSnapshot());
        assertFalse(r.canSkipParallel());
        r.advanceFrame(.1, NONE);
        assertEquals(0, r.sceneEffect().elapsedSeconds(), 1e-9);
        assertEquals(.32, r.screenView().blackout(), 1e-9);
        r.advanceFrame(.1, NONE);
        assertEquals(List.of("bell"), r.drainSceneSounds());
        assertEquals(t(2, 1), r.movement().position("player"));
        assertEquals(t(1, 4), r.movement().position("npc"));
        r.advanceFrame(.2, NONE);
        assertEquals(t(2, 4), r.movement().position("npc"));
        assertFalse(r.progress().flag("done"));
        r.advanceFrame(.2, NONE);
        assertTrue(r.progress().flag("done"));
        assertNull(r.sceneEffect());
        assertEquals(new ScreenView(0, 0, 0, 0), r.screenView());
        assertTrue(r.canSnapshot());
        var large = runtime(scene);
        large.advanceFrame(.8, held(RIGHT));
        assertEquals(r.snapshot(), large.snapshot());
    }

    @Test void parallelFailureDrainsAcceptedMovementWithoutStartingMoreOrConsumingOnce() {
        var group = new Parallel(List.of(
            new ParallelStep(0, new MoveActor("player", RIGHT, 3)),
            new ParallelStep(0, new MoveActor("npc", DOWN, 1)),
            new ParallelStep(.1, new PlaySound("not-played"))), false);
        var r = runtime(event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            group, new SetFlag("done", true)));
        r.advanceFrame(.2, held(RIGHT));
        assertTrue(r.locked("player"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.2, NONE);
        assertEquals(t(2, 1), r.movement().position("player"));
        assertTrue(r.movement().reservations().isEmpty());
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.drainSceneSounds().isEmpty());
        assertTrue(r.history().stream().anyMatch(x -> x.state() == State.FAILED));
        assertTrue(r.canSnapshot());
    }

    @Test void skipOnlyPresentationGroupDoesNotSkipFollowingDialogueOrReplaySound() {
        var clip = new SceneAnimation("gesture", List.of(new SceneAnimation.Frame(Pose.OFFERING, 0)),
            .25, SceneAnimation.Mode.ONCE, 1);
        var group = new Parallel(List.of(
            new ParallelStep(0, new PlayAnimation("npc", clip)),
            new ParallelStep(.2, new PlaySound("bell")),
            new ParallelStep(.5, new PlayEffect("spark", "npc", null, false, .25)),
            new ParallelStep(0, new ScreenCue(ScreenCueKind.SHAKE, .5, 4))), true);
        var r = runtime(event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            group, new Say("NPC", "Continue"), new SetFlag("done", true)));
        r.advanceFrame(.2, held(RIGHT));
        assertNotNull(r.animationFrame("npc"));
        assertTrue(r.canSkipParallel());
        var confirm = new RuntimeCoordinator.Input(null, null, false, true, List.of());
        r.advanceFrame(0, confirm);
        assertNull(r.animationFrame("npc"));
        assertEquals(Pose.OFFERING, r.pose("npc"));
        assertNull(r.sceneEffect());
        assertEquals(new ScreenView(0, 0, 0, 0), r.screenView());
        assertTrue(r.drainSceneSounds().isEmpty());
        assertEquals("Continue", r.dialogue().text());
        assertFalse(r.progress().flag("done"));
        r.advanceFrame(0, confirm);
        assertTrue(r.progress().flag("done"));
        assertEquals(Pose.STANDING, r.pose("npc"));
        assertTrue(r.canSnapshot());
    }

    @Test void parallelRejectsConflictingWritersUnsafeSkipAndUnknownActors() {
        assertThrows(IllegalArgumentException.class, () -> new Parallel(List.of(
            new ParallelStep(0, new MoveActor("npc", RIGHT, 1)),
            new ParallelStep(.1, new FaceActor("npc", LEFT))), false));
        assertThrows(IllegalArgumentException.class, () -> new ParallelStep(0, new SetFlag("bad", true)));
        assertThrows(IllegalArgumentException.class, () -> new ParallelStep(Double.NaN, new Wait(1)));
        assertThrows(IllegalArgumentException.class, () -> new Parallel(List.of(
            new ParallelStep(0, new MoveActor("npc", RIGHT, 1)), new ParallelStep(0, new Wait(1))), true));
        var group = new Parallel(List.of(new ParallelStep(0, new MoveActor("missing", RIGHT, 1)),
            new ParallelStep(0, new Wait(1))), false);
        assertThrows(IllegalArgumentException.class, () -> runtime(event("scene", "gate", LockScope.ALL,
            Repeat.ONCE, Eligibility.PLAYER, group)));
        assertThrows(IllegalArgumentException.class, () -> event("scene", "gate", LockScope.NONE,
            Repeat.ONCE, Eligibility.PLAYER, group));
    }

    @Test void dialoguePresentationIsPerLineAndDoesNotEnterSaveState() {
        var first = new Say("Player", "First", "player", "HAPPY");
        var second = new Say("NPC", "Second", "npc", "WORRIED");
        var withoutPortrait = new Say("Narrator", "Third");
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            first, second, withoutPortrait, new SetFlag("done", true));
        var catalog = new EventCatalog(Map.of("a", map("a", scene)));
        var r = new RuntimeCoordinator(catalog, "a");
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(first, r.dialogue());
        assertFalse(r.canSnapshot());
        var confirm = new RuntimeCoordinator.Input(null, null, false, true, List.of());
        r.advanceFrame(0, confirm);
        assertEquals(second, r.dialogue());
        r.advanceFrame(0, confirm);
        assertEquals(withoutPortrait, r.dialogue());
        assertNull(r.dialogue().portraitActor());
        assertNull(r.dialogue().expression());
        r.advanceFrame(0, confirm);
        assertTrue(r.progress().flag("done"));
        assertNull(r.dialogue());
        assertTrue(r.canSnapshot());
        var saved = r.snapshot();
        var restored = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved, restored.snapshot());
        assertNull(restored.dialogue());
        assertThrows(IllegalArgumentException.class, () -> new Say("Actor", "line", null, "HAPPY"));
        assertThrows(IllegalArgumentException.class, () -> new Say("Actor", "line", "player", "bad expression"));
    }

    @Test void screenCuesFollowLogicalTimeAndClearAfterScene() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new ScreenCue(ScreenCueKind.FADE_TO_BLACK, .25, .8),
            new Wait(.125), new ScreenCue(ScreenCueKind.FADE_FROM_BLACK, .25, 0),
            new ScreenCue(ScreenCueKind.FLASH, .25, .5),
            new ScreenCue(ScreenCueKind.SHAKE, .25, 8), new SetFlag("done", true));
        var r = runtime(scene);
        r.advanceFrame(.2, held(RIGHT));
        var positions = r.movement().positions();
        r.advanceFrame(.125, NONE);
        assertEquals(.4, r.screenView().blackout(), 1e-9);
        r.advanceFrame(.125, NONE);
        assertEquals(.8, r.screenView().blackout(), 1e-9);
        r.advanceFrame(.25, NONE);
        assertEquals(.4, r.screenView().blackout(), 1e-9);
        r.advanceFrame(.25, NONE);
        assertEquals(.5, r.screenView().flash(), 1e-9);
        assertFalse(r.canSnapshot());
        r.advanceFrame(.15, NONE);
        assertNotEquals(0d, r.screenView().shakeX());
        assertEquals(positions, r.movement().positions());
        r.advanceFrame(.25, NONE);
        assertTrue(r.progress().flag("done"));
        assertTrue(r.canSnapshot());
        assertEquals(new ScreenView(0, 0, 0, 0), r.screenView());
        assertThrows(IllegalArgumentException.class,
            () -> new ScreenCue(ScreenCueKind.FLASH, 2, 1));
    }

    @Test void timedSceneEffectsUseLogicalTimeAndLeaveNoSaveState() {
        var first = new PlayEffect("spark", "npc", null, false, .25);
        var second = new PlayEffect("smoke", null, t(0, 3), false, .125);
        var third = new PlayEffect("flash", null, null, true, .25);
        var prop = new ShowProp(PropStyle.PAPER, "Letter", "Text", "letter_image");
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            first, second, third, prop, new SetFlag("done", true));
        var catalog = new EventCatalog(Map.of("a", map("a", scene)));
        var r = new RuntimeCoordinator(catalog, "a");
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(first, r.sceneEffect().action());
        assertEquals(0, r.sceneEffect().elapsedSeconds(), 1e-9);
        var positions = r.movement().positions();
        assertFalse(r.canSnapshot());
        r.advanceFrame(.125, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(.125, r.sceneEffect().elapsedSeconds(), 1e-9);
        assertFalse(r.progress().flag("done"));
        r.advanceFrame(.125, NONE);
        assertEquals(second, r.sceneEffect().action());
        assertEquals(0, r.sceneEffect().elapsedSeconds(), 1e-9);
        r.advanceFrame(.125, NONE);
        assertEquals(third, r.sceneEffect().action());
        r.advanceFrame(.25, NONE);
        assertNull(r.sceneEffect());
        assertEquals(prop, r.prop());
        assertEquals(positions, r.movement().positions());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNull(r.prop());
        assertTrue(r.progress().flag("done"));
        assertTrue(r.canSnapshot());
        var saved = r.snapshot();
        var restored = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved, restored.snapshot());
        assertNull(restored.sceneEffect());
        assertNull(restored.prop());
    }

    @Test void sceneEffectsRejectAmbiguousTargetsInvalidDurationAndUnknownMapAnchors() {
        assertThrows(IllegalArgumentException.class, () -> new PlayEffect("spark", null, null, false, .1));
        assertThrows(IllegalArgumentException.class, () -> new PlayEffect("spark", "npc", t(0, 3), false, .1));
        assertThrows(IllegalArgumentException.class, () -> new PlayEffect("spark", null, null, true, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> map("a",
            event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
                new PlayEffect("spark", null, t(99, 99), false, .1))));
        assertThrows(IllegalArgumentException.class, () -> map("a",
            event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
                new PlayEffect("spark", "missing", null, false, .1))));
        assertThrows(IllegalArgumentException.class, () -> event("scene", "gate", LockScope.NONE,
            Repeat.ONCE, Eligibility.PLAYER, new PlayEffect("spark", null, null, true, .1)));
    }

    @Test void sceneSoundsAreOrderedTransientAndDoNotReplayOnRestore() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new PlaySound("knock"), new PlaySound("steps"), new Wait(.125),
            new PlaySound("door"), new SetFlag("done", true));
        var catalog = new EventCatalog(Map.of("a", map("a", scene)));
        var r = new RuntimeCoordinator(catalog, "a");
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(List.of("knock", "steps"), r.drainSceneSounds());
        assertTrue(r.drainSceneSounds().isEmpty());
        assertFalse(r.canSnapshot());
        r.advanceFrame(.125, NONE);
        assertEquals(List.of("door"), r.drainSceneSounds());
        assertTrue(r.progress().flag("done"));
        assertTrue(r.canSnapshot());
        var saved = r.snapshot();
        var restored = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved, restored.snapshot());
        assertTrue(restored.drainSceneSounds().isEmpty());
        restored.advanceFrame(0, NONE);
        assertTrue(restored.drainSceneSounds().isEmpty());
    }

    @Test void sceneSoundSurvivesMapTransferButNotLaterFramesOrCancelledActions() {
        var transfer = event("transfer", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new PlaySound("door"), new TransferMap("b", t(0, 1)));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", transfer), "b", map("b"))), "a");
        r.advanceFrame(.2, held(RIGHT));
        assertEquals("b", r.map().id());
        assertEquals(List.of("door"), r.drainSceneSounds());
        r.advanceFrame(0, NONE);
        assertTrue(r.drainSceneSounds().isEmpty());

        var choice = event("choice", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new PlaySound("before"), new ConfirmChoice("Continue?"), new PlaySound("after"), new SetFlag("done", true));
        var cancelled = runtime(choice);
        cancelled.advanceFrame(.2, held(RIGHT));
        assertEquals(List.of("before"), cancelled.drainSceneSounds());
        cancelled.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertTrue(cancelled.drainSceneSounds().isEmpty());
        assertFalse(cancelled.progress().flag("done"));
        assertTrue(cancelled.canSnapshot());
        assertThrows(IllegalArgumentException.class, () -> new PlaySound("../bad"));
        assertThrows(IllegalArgumentException.class, () -> event("invalid", "gate", LockScope.NONE,
            Repeat.REPEATABLE, Eligibility.PLAYER, new PlaySound("knock")));
    }

    @Test void conditionalNpcAppearsAfterEventAndDisappearsWithoutGhostCollision() {
        var show = event("show", "gate", LockScope.PARTICIPANTS, Repeat.REPEATABLE,
            Eligibility.PLAYER, new SetFlag("visible", true));
        var hide = new EventDefinition("hide", List.of(new ActorInteraction("npc")), List.of(),
            List.of(new Say("NPC", "Goodbye"), new SetFlag("visible", false)),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS);
        var map = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 1), Map.of("npc", t(2, 1)), Map.of("gate", GridRegion.tile("gate", t(1, 1))),
            List.of(show, hide), Map.of("npc", List.of(new FlagCondition("visible", true))));
        var catalog = new EventCatalog(Map.of("a", map));
        var r = new RuntimeCoordinator(catalog, "a");
        assertNull(r.movement().occupantAt(t(2, 1)));
        r.advanceFrame(.2, held(RIGHT));
        assertEquals("npc", r.movement().occupantAt(t(2, 1)));
        assertEquals(DOWN, r.facing("npc"));
        assertTrue(r.canSnapshot());
        var saved = r.snapshot();
        r = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved, r.snapshot());
        r.advanceFrame(0, NONE);
        r.advanceFrame(0, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertNotNull(r.dialogue());
        assertEquals("npc", r.movement().occupantAt(t(2, 1)));
        assertFalse(r.canSnapshot());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertFalse(r.progress().flag("visible"));
        assertNull(r.movement().occupantAt(t(2, 1)));
        assertNull(r.facing("npc"));
        assertFalse(r.movement().positions().containsKey("npc"));
        assertTrue(r.canSnapshot());
        var hiddenSave = r.snapshot();
        var restored = RuntimeCoordinator.restore(catalog, hiddenSave);
        assertEquals(hiddenSave, restored.snapshot());
        restored.advanceFrame(0, NONE);
        restored.advanceFrame(.2, held(RIGHT));
        assertEquals(t(2, 1), restored.movement().position("player"));
        assertNull(restored.movement().reservations().get(t(2, 1)));
    }

    @Test void blockedPresenceWaitsForAnchorAndLegacyStaticSaveIsPruned() {
        var show = event("show", "gate", LockScope.PARTICIPANTS, Repeat.REPEATABLE,
            Eligibility.PLAYER, new SetFlag("visible", true));
        var map = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 1), Map.of("npc", t(1, 1)), Map.of("gate", GridRegion.tile("gate", t(1, 1))),
            List.of(show), Map.of("npc", List.of(new FlagCondition("visible", true))));
        var catalog = new EventCatalog(Map.of("a", map));
        var r = new RuntimeCoordinator(catalog, "a");
        var old = new RuntimeCoordinator.Snapshot("a", Map.of("player", t(0, 1), "npc", t(1, 1)),
            Map.of("player", DOWN, "npc", DOWN), Map.of(), Set.of(), Set.of());
        assertEquals(r.snapshot(), RuntimeCoordinator.restore(catalog, old).snapshot());
        r.advanceFrame(.2, held(RIGHT));
        assertTrue(r.progress().flag("visible"));
        assertEquals("player", r.movement().occupantAt(t(1, 1)));
        assertFalse(r.movement().positions().containsKey("npc"));
        assertFalse(r.canSnapshot(), "Unsettled presence must not be saved");
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(t(2, 1), r.movement().position("player"));
        assertEquals("npc", r.movement().occupantAt(t(1, 1)));
        assertTrue(r.canSnapshot());
    }

    @Test void animationWaitUsesLogicalTimeAndCameraReturnsToPlayer() {
        var clip = new SceneAnimation("care", List.of(
            new SceneAnimation.Frame(Pose.TREATING, 1), new SceneAnimation.Frame(Pose.RESTING, 2)),
            .125, SceneAnimation.Mode.LOOP, 2);
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new FocusCamera("npc"), new PlayAnimation("npc", clip),
            new Say("NPC", "Done"), new SetFlag("done", true));
        var r = runtime(scene);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals("npc", r.cameraActor());
        assertEquals(clip.frames().getFirst(), r.animationFrame("npc"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.125, NONE);
        assertEquals(clip.frames().getLast(), r.animationFrame("npc"));
        r.advanceFrame(.125, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(clip.frames().getFirst(), r.animationFrame("npc"));
        assertNull(r.dialogue());
        r.advanceFrame(.25, NONE);
        assertNull(r.animationFrame("npc"));
        assertEquals(Pose.RESTING, r.pose("npc"));
        assertNotNull(r.dialogue());
        assertFalse(r.progress().flag("done"));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("done"));
        assertEquals("player", r.cameraActor());
        assertEquals(Pose.STANDING, r.pose("npc"));
        assertTrue(r.canSnapshot());
    }

    @Test void staticCameraTargetsSceneryThenReturnsToActorAndSaveBoundary() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new FocusTile(t(0, 3)), new Wait(.2), new FocusCamera("npc"), new Wait(.2));
        var r = runtime(scene);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(t(0, 3), r.cameraTile()); // Wall is a valid camera target.
        assertEquals(com.valuetodays.rpgnext.core.GroundAnchor.atTile(r.map().collision().grid(), 0, 3),
            r.cameraAnchor());
        assertFalse(r.canSnapshot());
        r.advanceFrame(.2, NONE);
        assertNull(r.cameraTile());
        assertEquals("npc", r.cameraActor());
        assertEquals(r.movement().renderAnchor("npc"), r.cameraAnchor());
        r.advanceFrame(.2, NONE);
        assertNull(r.cameraTile());
        assertEquals("player", r.cameraActor());
        assertTrue(r.canSnapshot());
        var invalid = event("invalid", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new FocusTile(t(12, 0)));
        assertThrows(IllegalArgumentException.class, () -> runtime(invalid));
        assertThrows(IllegalArgumentException.class, () -> event("unlocked", "gate", LockScope.NONE,
            Repeat.ONCE, Eligibility.PLAYER, new FocusTile(t(1, 1))));
    }

    @Test void invalidClipsAndMissingCameraTargetsAreRejected() {
        var frame = new SceneAnimation.Frame(Pose.STANDING, 0);
        assertThrows(IllegalArgumentException.class, () ->
            new SceneAnimation("bad", List.of(frame), 0, SceneAnimation.Mode.ONCE, 1));
        assertThrows(IllegalArgumentException.class, () ->
            new SceneAnimation("bad", List.of(frame), .1, SceneAnimation.Mode.ONCE, 2));
        assertThrows(IllegalArgumentException.class, () ->
            new SceneAnimation.Frame(Pose.STANDING, 3));
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new FocusCamera("guest"), new SetFlag("done", true));
        var m = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 1), Map.of("guest", t(2, 2)), Map.of("gate", GridRegion.tile("gate", t(1, 1))),
            List.of(scene), Map.of(), Set.of("guest"));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", m)), "a");
        r.advanceFrame(.2, held(RIGHT));
        assertNull(r.activeEvent());
        assertEquals("player", r.cameraActor());
        assertFalse(r.progress().flag("done"));
        assertTrue(r.canSnapshot());
    }

    @Test void poseAndPropAreExecutionScopedAndConfirmationDoesNotGrantItems() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new PoseActor("npc", Pose.WOUNDED),
            new ShowProp(PropStyle.PAPER, "Letter", "Message"),
            new ConfirmChoice("Continue?"), new SetFlag("done", true));
        var r = runtime(scene);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(Pose.WOUNDED, r.pose("npc"));
        assertEquals("Letter", r.prop().title());
        assertFalse(r.canSnapshot());
        assertFalse(r.progress().flag("done"));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertNotNull(r.prop());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNull(r.prop());
        assertNotNull(r.choicePrompt());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(Pose.STANDING, r.pose("npc"));
        assertNull(r.prop());
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.canSnapshot());
    }

    @Test void poseRejectsAbsentActorWithoutStateLeak() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new PoseActor("guest", Pose.RESTING), new SetFlag("done", true));
        var m = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 1), Map.of("guest", t(2, 2)), Map.of("gate", GridRegion.tile("gate", t(1, 1))),
            List.of(scene), Map.of(), Set.of("guest"));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", m)), "a");
        r.advanceFrame(.2, held(RIGHT));
        assertNull(r.activeEvent());
        assertEquals(Pose.STANDING, r.pose("guest"));
        assertFalse(r.progress().flag("done"));
        assertTrue(r.canSnapshot());
    }

    @Test void boundOrdinaryNpcOccupancyFollowsLeaderAtStableBoundary() {
        var leader = new java.util.concurrent.atomic.AtomicReference<>("char_b");
        var catalog = new EventCatalog(Map.of("a", map("a")));
        var identities = new SceneActorIdentities(Map.of("npc", "char_b"));
        var r = new RuntimeCoordinator(catalog, "a", (destination, spawn) -> {}, () -> null,
            flags -> {}, identities, leader::get);
        assertFalse(r.movement().positions().containsKey("npc"));
        assertTrue(r.canSnapshot());
        assertTrue(r.canRepresentLeader("char_b"));
        leader.set("char_a");
        r.advanceFrame(0, NONE);
        assertEquals(t(0, 4), r.movement().position("npc"));
        assertFalse(r.canRepresentLeader("char_b"));
        assertEquals(DOWN, r.facing("npc"));
    }

    @Test void temporaryActorCannotDuplicateLeaderAndCanRetryAfterLeaderChanges() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new SpawnActor("guest", t(2, 2), UP), new Say("Guest", "Arrived"),
            new DespawnActor("guest"), new SetFlag("done", true));
        var m = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 1), Map.of("guest", t(2, 2)), Map.of("gate", GridRegion.tile("gate", t(1, 1))),
            List.of(scene), Map.of(), Set.of("guest"));
        var leader = new java.util.concurrent.atomic.AtomicReference<>("char_b");
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", m)), "a", (destination, spawn) -> {},
            () -> null, flags -> {}, new SceneActorIdentities(Map.of("guest", "char_b")), leader::get);
        r.advanceFrame(.2, held(RIGHT));
        assertFalse(r.movement().positions().containsKey("guest"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertFalse(r.locked("player"));
        assertTrue(r.canSnapshot());
        leader.set("char_a");
        r.advanceFrame(0, NONE); // release direction suppression after scene lock
        r.advanceFrame(.2, held(LEFT));
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(t(2, 2), r.movement().position("guest"));
        assertEquals(UP, r.facing("guest"));
        assertNotNull(r.dialogue());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("done"));
        assertFalse(r.movement().positions().containsKey("guest"));
        assertTrue(r.canSnapshot());
    }

    @Test void temporaryActorCanEnterWalkAndLeaveWithoutLeakingIntoSave() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new SpawnActor("guest", t(2, 2), UP), new MoveActor("guest", RIGHT, 2),
            new Say("Guest", "Arrived"), new DespawnActor("guest"), new SetFlag("done", true));
        var m = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 1), Map.of("guest", t(2, 2)), Map.of("gate", GridRegion.tile("gate", t(1, 1))),
            List.of(scene), Map.of(), Set.of("guest"));
        var catalog = new EventCatalog(Map.of("a", m));
        var r = new RuntimeCoordinator(catalog, "a");
        assertFalse(r.movement().positions().containsKey("guest"));
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(t(2, 2), r.movement().position("guest"));
        assertTrue(r.locked("guest"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.4, NONE);
        assertEquals(t(4, 2), r.movement().position("guest"));
        assertNotNull(r.dialogue());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("done"));
        assertFalse(r.movement().positions().containsKey("guest"));
        assertFalse(r.locked("guest"));
        assertTrue(r.movement().reservations().isEmpty());
        assertTrue(r.canSnapshot());
        assertEquals(r.snapshot(), RuntimeCoordinator.restore(catalog, r.snapshot()).snapshot());
    }

    @Test void authoredScenePathRejectsStaticWallsAndOutOfBoundsBeforeRuntime() {
        var gate = Map.of("gate", GridRegion.tile("gate", t(1, 1)));
        var anchors = Map.of("guest", t(2, 2));
        for (var move : List.of(new MoveActor("guest", RIGHT, 2), new MoveActor("guest", UP, 4))) {
            var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
                new SpawnActor("guest", t(2, 2), UP), move);
            var failure = assertThrows(IllegalArgumentException.class, () ->
                new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of(t(3, 2))),
                    t(0, 1), anchors, gate, List.of(scene), Map.of(), Set.of("guest")));
            assertTrue(failure.getMessage().contains("Blocked authored scene path: a/scene/guest"));
        }
    }

    @Test void temporaryActorIsCleanedAfterBlockedMoveOrCancelAndOnceRemainsEligible() {
        for (Action next : List.of(new MoveActor("guest", UP, 1), new ConfirmChoice("Continue?"))) {
            var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
                new SpawnActor("guest", t(2, 2), UP), next, new SetFlag("done", true));
            var m = new EventMap("a", new CollisionMap(new TileMap(6, 6, 32), Set.of()),
                t(0, 1), Map.of("guest", t(2, 2), "blocker", t(2, 3)),
                Map.of("gate", GridRegion.tile("gate", t(1, 1))),
                List.of(scene), Map.of(), Set.of("guest"));
            var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", m)), "a");
            r.advanceFrame(.2, held(RIGHT));
            if (next instanceof ConfirmChoice) {
                assertNotNull(r.choicePrompt());
                r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
            }
            assertNull(r.activeEvent());
            assertFalse(r.movement().positions().containsKey("guest"));
            assertFalse(r.locked("guest"));
            assertFalse(r.progress().flag("done"));
            assertTrue(r.progress().completedOnce().isEmpty());
            assertTrue(r.canSnapshot());
            assertTrue(r.movement().reservations().isEmpty());
        }
    }

    @Test void sceneMoveUsesCommittedGridStepsAndDoesNotFireExplorationTriggers() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new FaceActor("npc", UP), new MoveActor("npc", RIGHT, 2), new Wait(.1),
            new Say("NPC", "Arrived"), new SetFlag("scene_done", true));
        var incidental = event("incidental", "npcGate", LockScope.NONE, Repeat.REPEATABLE,
            Eligibility.ALL, new SetFlag("incidental", true));
        var r = runtime(scene, incidental);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(Phase.MOVE_WAIT, r.activeEvent().phase());
        assertEquals(t(0, 4), r.movement().position("npc"));
        assertEquals(t(1, 4), r.movement().process("npc").target());
        assertTrue(r.locked("player"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.1, held(UP));
        assertEquals(t(0, 4), r.movement().position("npc"));
        assertNull(r.dialogue());
        r.advanceFrame(.1, NONE);
        assertEquals(t(1, 4), r.movement().position("npc"));
        assertFalse(r.progress().flag("incidental"));
        r.advanceFrame(.2, NONE);
        assertEquals(t(2, 4), r.movement().position("npc"));
        assertEquals(Phase.TIMED_WAIT, r.activeEvent().phase());
        r.advanceFrame(.1, NONE);
        assertEquals("Arrived", r.dialogue().text());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("scene_done"));
        assertEquals(t(1, 1), r.movement().position("player"));
        assertEquals(RIGHT, r.facing("npc"));
        assertTrue(r.movement().reservations().isEmpty());
        assertTrue(r.canSnapshot());
    }

    @Test void blockedSceneMoveFailsWithoutTeleportOrConsumingOnce() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new MoveActor("npc", DOWN, 1), new SetFlag("done", true));
        var r = runtime(scene);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertNull(r.activeEvent());
        assertEquals(t(0, 4), r.movement().position("npc"));
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.history().stream().anyMatch(trace -> trace.state() == State.FAILED));
        assertFalse(r.locked("npc"));
        assertTrue(r.movement().reservations().isEmpty());
    }

    @Test void multiOptionChoiceSelectsOnlyOneBranchThenCommonTail() {
        var options = java.util.stream.IntStream.range(0, 4).mapToObj(i -> new DialogueOption(
            "option_" + i, "Option " + i, List.of(new Say("NPC", "Branch " + i),
                new SetFlag("selected_" + i, true)))).toList();
        for (int selected = 0; selected < options.size(); selected++) {
            var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
                new DialogueChoice("Choose", options), new Say("NPC", "Common"), new SetFlag("done", true));
            var r = runtime(scene);
            r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, true, List.of()));
            assertNotNull(r.dialogueChoice());
            assertNull(r.choicePrompt());
            assertEquals(0, r.dialogueChoiceIndex());
            assertFalse(r.canSnapshot());
            var pos = r.movement().position("player");
            for (int i = 0; i < selected; i++) {
                r.advanceFrame(0, new RuntimeCoordinator.Input(DOWN, DOWN, true, true, List.of()));
                assertNotNull(r.dialogueChoice());
                assertEquals(i + 1, r.dialogueChoiceIndex());
                r.advanceFrame(.1, held(DOWN));
                assertEquals(i + 1, r.dialogueChoiceIndex());
                assertEquals(pos, r.movement().position("player"));
            }
            r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, true, List.of()));
            assertNull(r.dialogueChoice());
            assertEquals("Branch " + selected, r.dialogue().text());
            assertFalse(r.canSnapshot());
            assertTrue(r.progress().flags().isEmpty());
            r.advanceFrame(0, NONE);
            assertEquals("Branch " + selected, r.dialogue().text());
            r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertEquals("Common", r.dialogue().text());
            for (int i = 0; i < options.size(); i++) {
                assertEquals(i == selected, r.progress().flag("selected_" + i));
            }
            assertFalse(r.progress().flag("done"));
            r.advanceFrame(0, NONE);
            r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertTrue(r.progress().flag("done"));
            assertEquals(1, r.progress().completedOnce().size());
            assertTrue(r.canSnapshot());
            assertEquals(1, r.history().stream().filter(trace -> "CHOICE".equals(trace.actionType())
                && trace.outcome() == Outcome.SUCCESS).count());
        }
    }

    @Test void multiOptionCancelWrapsSelectionAndDoesNotConsumeOnce() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new Say("NPC", "Question"), new DialogueChoice("Choose", List.of(
                new DialogueOption("yes", "Yes", List.of(new SetFlag("yes", true))),
                new DialogueOption("no", "No", List.of(new SetFlag("no", true))))));
        var r = runtime(scene);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(0, r.dialogueChoiceIndex());
        r.advanceFrame(0, new RuntimeCoordinator.Input(UP, UP, false, true, List.of()));
        assertEquals(1, r.dialogueChoiceIndex());
        r.advanceFrame(0, new RuntimeCoordinator.Input(DOWN, DOWN, false, false, List.of()));
        assertEquals(0, r.dialogueChoiceIndex());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, true, List.of(), true));
        assertNull(r.activeEvent());
        assertTrue(r.progress().flags().isEmpty());
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.canSnapshot());
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertNotNull(r.dialogue());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(0, r.dialogueChoiceIndex());
        r.advanceFrame(0, NONE);
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("yes"));
        assertFalse(r.progress().flag("no"));
        assertEquals(1, r.progress().completedOnce().size());
    }

    @Test void explicitChoiceCancelPreservesEligibilityAndConfirmCompletes() {
        var scene = event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new ConfirmChoice("Continue?"), new SetFlag("done", true));
        var r = runtime(scene);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals("Continue?", r.choicePrompt().prompt());
        assertFalse(r.canSnapshot());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of(), true));
        assertNull(r.activeEvent());
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.canSnapshot());
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertNotNull(r.choicePrompt());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("done"));
        assertEquals(1, r.progress().completedOnce().size());
        assertTrue(r.canSnapshot());
    }

    @Test void arrivalNotAcceptanceOrIntermediateAnchorTriggersEvent() {
        var r = runtime(event("gate", "gate", LockScope.NONE, Repeat.REPEATABLE,
            Eligibility.PLAYER, new ShowMessage("arrived")));
        r.advanceFrame(.1, held(RIGHT));
        assertEquals(ACCEPTED, r.lastRequest("player").result());
        assertEquals(t(0, 1), r.movement().position("player"));
        assertTrue(r.history().isEmpty());
        r.advanceFrame(.1, NONE);
        assertEquals(t(1, 1), r.movement().position("player"));
        assertEquals(SUCCESS, r.lastCompletion("player").result());
        assertEquals(List.of("gate"), completed(r));
        r.advanceFrame(10, NONE);
        assertEquals(List.of("gate"), completed(r));
    }

    @Test void lockingWaitPreventsNextStepAndRequiresReleaseWhileNpcContinues() {
        var r = runtime(event("gate", "gate", LockScope.PARTICIPANTS, Repeat.REPEATABLE,
            Eligibility.PLAYER, new Wait(.3), new SetFlag("done", true)));
        r.advanceFrame(.1, new RuntimeCoordinator.Input(null, RIGHT, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        r.advanceFrame(.1, new RuntimeCoordinator.Input(UP, RIGHT, false, false, List.of()));
        assertEquals(t(1, 1), r.movement().position("player"));
        assertEquals(MovementState.IDLE, r.movement().state("player"));
        assertNull(r.buffered());
        assertTrue(r.locked("player"));
        assertFalse(r.locked("npc"));
        r.advanceFrame(.3, new RuntimeCoordinator.Input(null, RIGHT, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        assertTrue(r.progress().flag("done"));
        assertFalse(r.locked("player"));
        assertEquals(t(2, 4), r.movement().position("npc"));
        r.advanceFrame(.8, held(RIGHT));
        assertEquals(t(1, 1), r.movement().position("player"));
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(t(2, 1), r.movement().position("player"));
    }

    @Test void noneEventDoesNotClearBufferOrStopContinuousMovement() {
        var r = runtime(event("gate", "gate", LockScope.NONE, Repeat.REPEATABLE,
            Eligibility.PLAYER, new Wait(.3)));
        r.advanceFrame(.1, held(RIGHT));
        r.advanceFrame(.1, new RuntimeCoordinator.Input(UP, RIGHT, false, false, List.of()));
        assertEquals(UP, r.movement().process("player").direction());
        assertFalse(r.suppressingArrows());
        r.advanceFrame(.4, held(RIGHT));
        assertEquals(t(2, 2), r.movement().position("player"));
        assertEquals(List.of("gate"), completed(r));
    }

    @Test void interactionFacingBlockedTileAndConfirmNotReused() {
        var wall = new EventDefinition("wall", List.of(new RegionInteraction("wall")), List.of(),
            List.of(new WaitForConfirm(), new WaitForConfirm()), Eligibility.PLAYER,
            Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS);
        var r = runtime(wall);
        r.advanceFrame(.2, held(UP));
        r.advanceFrame(0, held(UP));
        assertEquals(STATIC_BLOCKED, r.lastRequest("player").result());
        assertEquals(UP, r.facing("player"));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, true, List.of()));
        assertEquals(0, r.activeEvent().actionIndex());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(1, r.activeEvent().actionIndex());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNull(r.activeEvent());
        assertEquals(List.of("wall"), completed(r));
    }

    @Test void movingInteractionTargetSettlesThenStaleRequestCancels() {
        var talk = new EventDefinition("talk", List.of(new ActorInteraction("npc")), List.of(),
            List.of(new WaitForConfirm()), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.PARTICIPANTS);
        var r = runtime(talk);
        r.advanceFrame(.2, held(UP));
        // Player at (0,2), walk around wall to (1,4), face NPC at (0,4).
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        r.advanceFrame(.2, held(UP));
        r.advanceFrame(.2, NONE);
        r.advanceFrame(0, held(LEFT));
        assertEquals(ENTITY_BLOCKED, r.lastRequest("player").result());
        r.advanceFrame(.1, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", UP))));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertEquals(Phase.SETTLING, r.activeEvent().phase());
        assertTrue(r.locked("npc"));
        r.advanceFrame(.1, NONE);
        assertNull(r.activeEvent());
        assertFalse(r.locked("npc"));
        assertEquals(t(0, 5), r.movement().position("npc"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.history().stream().anyMatch(x -> x.state() == State.CANCELLED));
    }

    @Test void simultaneousArrivalsAndAllLockFinishExistingNpcStep() {
        var player = event("player", "gate", LockScope.ALL, Repeat.REPEATABLE,
            Eligibility.PLAYER, new Wait(.2), new ShowMessage("player"));
        var npc = event("npc", "npcGate", LockScope.NONE, Repeat.REPEATABLE,
            Eligibility.NPC, new ShowMessage("npc"));
        var r = runtime(player, npc);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(null, RIGHT, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        assertEquals(t(1, 4), r.movement().position("npc"));
        assertEquals(List.of("npc"), completed(r));
        assertTrue(r.locked("npc"));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(null, RIGHT, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        assertEquals(t(1, 4), r.movement().position("npc"));
        assertEquals(List.of("npc", "player"), completed(r));
    }

    @Test void allLockSettlesAnAlreadyAcceptedNpcStepBeforeFirstAction() {
        var r = runtime(event("gate", "gate", LockScope.ALL, Repeat.REPEATABLE,
            Eligibility.PLAYER, new Wait(.1), new SetFlag("done", true)));
        r.advanceFrame(.1, held(RIGHT));
        r.advanceFrame(.1, new RuntimeCoordinator.Input(null, RIGHT, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        assertEquals(Phase.SETTLING, r.activeEvent().phase());
        assertTrue(r.locked("npc"));
        assertEquals(t(0, 4), r.movement().position("npc"));
        assertEquals(MovementState.MOVING, r.movement().state("npc"));
        r.advanceFrame(.1, NONE);
        assertEquals(t(1, 4), r.movement().position("npc"));
        assertEquals(Phase.TIMED_WAIT, r.activeEvent().phase());
        assertFalse(r.progress().flag("done"));
        r.advanceFrame(.1, NONE);
        assertTrue(r.progress().flag("done"));
        assertFalse(r.locked("npc"));
        assertNull(r.activeEvent());
    }

    private static EventDefinition continuation(String id, List<Condition> conditions, Action... actions) {
        return new EventDefinition(id, List.of(new SceneContinuation(id)), conditions, List.of(actions),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
    }

    @Test void crossMapPresentationCarriesThroughPendingFrameAndClearsOnCompletion() {
        var cue = new EnvironmentCue(null, null, "SILENT", "SILENT", false);
        var start = event("start", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            cue, new ScreenCue(ScreenCueKind.FADE_TO_BLACK, .3, 1),
            new TransferMap("b", t(0, 1), "arrival", true, true));
        var arrival = continuation("arrival", List.of(), new ScreenCue(ScreenCueKind.FADE_FROM_BLACK, .4, 1),
            new Say("NPC", "Arrived"));
        var catalog = new EventCatalog(Map.of("a", map("a", start), "b", map("b", arrival)));
        var r = new RuntimeCoordinator(catalog, "a");
        r.advanceFrame(.2, held(RIGHT));
        r.advanceFrame(.3, NONE);
        assertEquals("b", r.map().id());
        assertNull(r.activeEvent());
        assertTrue(r.scriptedArrival());
        assertEquals("arrival", r.presentationEvent().eventId());
        assertEquals(1, r.screenView().blackout(), 1e-9);
        assertEquals(cue, r.environmentCue());
        assertTrue(r.locked("player"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(1, new RuntimeCoordinator.Input(RIGHT, RIGHT, true, true, List.of()));
        assertEquals(1, r.screenView().blackout(), 1e-9);
        r.advanceFrame(.2, NONE);
        assertEquals(.5, r.screenView().blackout(), 1e-9);
        r.advanceFrame(.2, NONE);
        assertEquals(0, r.screenView().blackout(), 1e-9);
        assertNotNull(r.dialogue());
        assertEquals(cue, r.environmentCue());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNull(r.environmentCue());
        assertNull(r.presentationEvent());
        assertTrue(r.canSnapshot());
        var restored = RuntimeCoordinator.restore(catalog, r.snapshot());
        assertFalse(restored.scriptedArrival());
        assertEquals(new ScreenView(0, 0, 0, 0), restored.screenView());
        assertNull(restored.environmentCue());
    }

    @Test void crossMapPresentationIsOptInAndClearsAfterFailureOrReset() {
        var cue = new EnvironmentCue(null, null, "SILENT", "SILENT", false);
        var arrival = continuation("arrival", List.of(), new MoveActor("npc", DOWN, 1));
        for (boolean carry : List.of(false, true)) {
            var start = event("start", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
                cue, new ScreenCue(ScreenCueKind.FADE_TO_BLACK, .2, 1),
                new TransferMap("b", t(0, 1), "arrival", carry, carry));
            var catalog = new EventCatalog(Map.of("a", map("a", start), "b", map("b", arrival)));
            var r = new RuntimeCoordinator(catalog, "a");
            r.advanceFrame(.2, held(RIGHT));
            r.advanceFrame(.2, NONE);
            assertEquals("b", r.map().id());
            assertEquals(carry ? 1 : 0, r.screenView().blackout(), 1e-9);
            assertEquals(carry ? cue : null, r.environmentCue());
            assertEquals(carry, r.scriptedArrival());
            r.advanceFrame(0, NONE);
            assertNull(r.presentationEvent());
            assertNull(r.environmentCue());
            assertEquals(new ScreenView(0, 0, 0, 0), r.screenView());
            assertTrue(r.canSnapshot());
            var reset = new RuntimeCoordinator(catalog, "a");
            reset.advanceFrame(.2, held(RIGHT));
            reset.advanceFrame(.2, NONE);
            reset.resetMap("a", t(0, 1));
            assertNull(reset.environmentCue());
            assertFalse(reset.scriptedArrival());
            assertEquals(new ScreenView(0, 0, 0, 0), reset.screenView());
        }
        assertThrows(IllegalArgumentException.class, () -> new TransferMap("b", t(0, 1), null, true, false));
    }

    @Test void linkedSceneStartsOnNextFrameAndDoesNotReuseInputOrSaveBetweenSegments() {
        var start = event("start", "gate", LockScope.ALL, Repeat.REPEATABLE, Eligibility.PLAYER,
            new SetFlag("ready", true), new TransferMap("b", t(1, 1), "arrival"));
        var arrival = continuation("arrival", List.of(new FlagCondition("ready", true)),
            new Say("NPC", "Arrived"), new MoveActor("npc", RIGHT, 1),
            new TransferMap("c", t(0, 1), "finish"));
        var finish = continuation("finish", List.of(), new Say("NPC", "Next day"),
            new CommitFlags(Map.of("finished", false), Map.of("finished", true)));
        var catalog = new EventCatalog(Map.of("a", map("a", start), "b", map("b", arrival),
            "c", map("c", finish)));
        var r = new RuntimeCoordinator(catalog, "a");
        r.advanceFrame(2, held(RIGHT));
        assertEquals("b", r.map().id());
        assertNull(r.activeEvent());
        assertEquals("arrival", r.pendingEvents().getFirst().eventId());
        assertFalse(r.canSnapshot());
        assertThrows(IllegalStateException.class, r::snapshot);
        var confirmAndMove = new RuntimeCoordinator.Input(RIGHT, RIGHT, true, true, List.of());
        r.advanceFrame(2, confirmAndMove);
        assertEquals("Arrived", r.dialogue().text());
        assertEquals(t(1, 1), r.movement().position("player"));
        assertTrue(r.locked("player"));
        r.advanceFrame(1, confirmAndMove);
        assertEquals("c", r.map().id());
        assertFalse(r.canSnapshot());
        r.advanceFrame(1, confirmAndMove);
        assertEquals("Next day", r.dialogue().text());
        assertFalse(r.progress().flag("finished"));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("finished"));
        assertTrue(r.canSnapshot());
        var saved = r.snapshot();
        var restored = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved, restored.snapshot());
        assertNull(restored.activeEvent());
        assertTrue(restored.pendingEvents().isEmpty());
        r.resetMap("b", t(0, 1));
        r.advanceFrame(.2, NONE);
        assertNull(r.activeEvent());
        assertTrue(r.pendingEvents().isEmpty());
    }

    @Test void ineligibleContinuationFailsBeforePublishingDestination() {
        var start = event("start", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new TransferMap("b", t(0, 1), "arrival"));
        var arrival = continuation("arrival", List.of(new FlagCondition("ready", true)),
            new Say("NPC", "Arrived"));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", start),
            "b", map("b", arrival))), "a");
        long load = r.mapLoadId();
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(load, r.mapLoadId());
        assertEquals("a", r.map().id());
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.history().stream().anyMatch(x -> x.state() == State.FAILED));
        assertTrue(r.canSnapshot());
    }

    @Test void invalidAndCyclicContinuationReferencesAreRejected() {
        var missing = event("start", "gate", LockScope.ALL, Repeat.REPEATABLE, Eligibility.PLAYER,
            new TransferMap("b", t(0, 1), "missing"));
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", map("a", missing),
            "b", map("b"))));
        var a = continuation("a_scene", List.of(), new TransferMap("b", t(0, 1), "b_scene"));
        var b = continuation("b_scene", List.of(), new TransferMap("a", t(0, 1), "a_scene"));
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", map("a", a),
            "b", map("b", b))));
        var normal = event("normal", "gate", LockScope.ALL, Repeat.REPEATABLE, Eligibility.PLAYER,
            new Say("NPC", "Normal"));
        var start = event("start", "gate", LockScope.ALL, Repeat.REPEATABLE, Eligibility.PLAYER,
            new TransferMap("b", t(0, 1), "normal"));
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", map("a", start),
            "b", map("b", normal))));
    }

    @Test void transferCompletesThenDiscardsOldRemainderAndResetPreservesProgress() {
        var toB = event("toB", "gate", LockScope.PARTICIPANTS, Repeat.ONCE,
            Eligibility.PLAYER, new SetFlag("visited", true), new TransferMap("b", t(1, 1)));
        var toA = event("toA", "gate", LockScope.PARTICIPANTS, Repeat.REPEATABLE,
            Eligibility.PLAYER, new TransferMap("a", t(0, 1)));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", toB),
            "b", map("b", toA))), "a");
        long old = r.mapLoadId();
        r.advanceFrame(2, held(RIGHT));
        assertEquals("b", r.map().id());
        assertNotEquals(old, r.mapLoadId());
        assertEquals(t(1, 1), r.movement().position("player"));
        assertTrue(r.history().isEmpty());
        assertTrue(r.previousHistory().stream().anyMatch(x -> x.state() == State.COMPLETED));
        assertTrue(r.progress().flag("visited"));
        assertTrue(r.progress().completedOnce().contains(new GameProgress.EventKey("a", "toB")));
        r.advanceFrame(1, held(RIGHT));
        assertEquals(t(1, 1), r.movement().position("player"));
        r.resetMap("a", t(0, 1));
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals("a", r.map().id());
        assertEquals(t(1, 1), r.movement().position("player"));
    }

    @Test void preparationFailureKeepsMapAndDoesNotConsumeOnce() {
        var e = event("transfer", "gate", LockScope.PARTICIPANTS, Repeat.ONCE,
            Eligibility.PLAYER, new SetFlag("partial", true), new TransferMap("b", t(0, 1)));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", e), "b", map("b"))),
            "a", (destination, spawn) -> {
                if (destination.id().equals("b")) {
                    throw new IllegalStateException("injected");
                }
            });
        long load = r.mapLoadId();
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(load, r.mapLoadId());
        assertEquals(t(1, 1), r.movement().position("player"));
        assertTrue(r.progress().flag("partial"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertFalse(r.locked("player"));
        assertTrue(r.history().stream().anyMatch(x -> x.state() == State.FAILED));
        r.advanceFrame(0, NONE);
        r.advanceFrame(.2, held(RIGHT));
        assertEquals(t(2, 1), r.movement().position("player"));
    }

    @Test void npcCanEnterPlayerTransferRegionWithoutTransferring() {
        var transfer = event("portal", "npcGate", LockScope.PARTICIPANTS, Repeat.REPEATABLE,
            Eligibility.PLAYER, new TransferMap("b", t(0, 1)));
        var npcEvent = event("npc_notice", "npcGate", LockScope.NONE, Repeat.REPEATABLE,
            Eligibility.NPC, new ShowMessage("npc arrived"));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", transfer, npcEvent),
            "b", map("b"))), "a");
        long load = r.mapLoadId();
        r.advanceFrame(.2, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        assertEquals("a", r.map().id());
        assertEquals(load, r.mapLoadId());
        assertEquals(t(1, 4), r.movement().position("npc"));
        assertEquals(SUCCESS, r.lastCompletion("npc").result());
        assertEquals(List.of("npc_notice"), completed(r));
        assertFalse(r.history().stream().anyMatch(x -> x.eventId().equals("portal")));
        assertFalse(r.locked("npc"));
    }

    @Test void waitAndArrivalTieResolvesActiveActionBeforeNewFactExecutes() {
        var first = event("gate", "gate", LockScope.NONE, Repeat.REPEATABLE,
            Eligibility.PLAYER, new Wait(.2), new SetFlag("ready", true));
        var next = new EventDefinition("npc", List.of(new PositionTrigger(Transition.ENTER, "npcGate")),
            List.of(new FlagCondition("ready", true)), List.of(new ShowMessage("npc after wait")),
            Eligibility.NPC, Repeat.REPEATABLE, 100, LockScope.NONE);
        var r = runtime(first, next);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(Phase.TIMED_WAIT, r.activeEvent().phase());
        r.advanceFrame(.2, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))));
        assertEquals(t(1, 4), r.movement().position("npc"));
        assertEquals(List.of("gate", "npc"), completed(r));
        assertEquals(List.of("npc after wait"), messages(r));
    }

    @Test void lockingWaitTimeAndInputGateAcrossFourteenSchedules() {
        for (var config : List.of(MovementConfig.NORMAL, MovementConfig.SLOW)) {
            for (int fps : new int[]{15, 30, 60, 144, 240, 0, -1}) {
                double d = config.secondsPerTile();
                var r = runtime(event("gate", "gate", LockScope.PARTICIPANTS, Repeat.REPEATABLE,
                    Eligibility.PLAYER, new Wait(d * 1.5), new SetFlag("done", true)));
                r.setConfig(config);
                double total = d * 3;
                double elapsed = 0;
                int index = 0;
                while (elapsed < total) {
                    double chunk = fps > 0 ? 1.0 / fps
                        : fps == 0 ? new double[]{.13, .007, .41, .021}[index++ % 4] : total;
                    double dt = Math.min(chunk, total - elapsed);
                    r.advanceFrame(dt, held(RIGHT));
                    elapsed += dt;
                }
                String label = config + "/" + fps;
                assertEquals(t(1, 1), r.movement().position("player"), label);
                assertEquals(MovementState.IDLE, r.movement().state("player"), label);
                assertTrue(r.movement().reservations().isEmpty(), label);
                assertTrue(r.progress().flag("done"), label);
                assertFalse(r.locked("player"), label);
                assertTrue(r.suppressingArrows(), label);
                assertEquals(List.of("gate"), completed(r), label);
                r.advanceFrame(0, NONE);
                r.advanceFrame(d, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
                assertEquals(t(2, 1), r.movement().position("player"), label);
            }
        }
    }

    @Test void timingMatrixUsesEquivalentElapsedTimeAcrossFourteenSchedules() {
        for (var config : List.of(MovementConfig.NORMAL, MovementConfig.SLOW)) {
            for (int fps : new int[]{15, 30, 60, 144, 240, 0, -1}) {
                double d = config.secondsPerTile();
                var r = runtime(event("gate", "gate", LockScope.NONE, Repeat.REPEATABLE,
                    Eligibility.PLAYER, new Wait(d * .5), new ShowMessage("done")));
                r.setConfig(config);
                double total = d * 2.5;
                double elapsed = 0;
                int index = 0;
                while (elapsed < total) {
                    double chunk = fps > 0 ? 1.0 / fps
                        : fps == 0 ? new double[]{.13, .007, .41, .021}[index++ % 4] : total;
                    double dt = Math.min(chunk, total - elapsed);
                    r.advanceFrame(dt, held(RIGHT));
                    elapsed += dt;
                }
                String label = config + "/" + fps;
                assertEquals(t(2, 1), r.movement().position("player"), label);
                assertEquals(t(3, 1), r.movement().process("player").target(), label);
                assertEquals(.5, r.movement().process("player").progress(), 1e-9, label);
                assertEquals(Map.of(t(3, 1), "player"), r.movement().reservations(), label);
                assertEquals(List.of("gate"), completed(r), label);
                assertEquals(List.of("done"), messages(r), label);
            }
        }
    }

    @Test
    void manualTimingOnlyChangesTheNextAcceptedStepAndDoesNotLeakToNpcs() {
        var r = runtime();
        var quick = new MovementConfig(.1);
        r.advanceFrame(.04, held(RIGHT));
        r.advanceFrame(.17, new RuntimeCoordinator.Input(null, RIGHT, false, false,
            List.of(new RuntimeCoordinator.MoveInput("npc", RIGHT))).withManualStepTiming(quick));
        assertEquals(t(1, 1), r.movement().position("player"));
        assertEquals(.1, r.movement().process("player").durationSeconds());
        assertEquals(.2, r.movement().process("npc").durationSeconds());
        r.advanceFrame(.1, held(RIGHT));
        assertEquals(t(2, 1), r.movement().position("player"));
        assertEquals(.2, r.movement().process("player").durationSeconds());
        assertEquals(MovementConfig.NORMAL, r.movement().config());
    }

    @Test
    void fastManualInputStillChecksWallsAndStopsAtTheFirstTransfer() {
        var quick = new MovementConfig(.1);
        var r = runtime();
        r.advanceFrame(.35, held(UP).withManualStepTiming(quick));
        assertEquals(t(0, 2), r.movement().position("player"));
        var transfer = event("transfer", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new TransferMap("b", t(0, 1)));
        var travel = new RuntimeCoordinator(new EventCatalog(Map.of("a", map("a", transfer), "b", map("b"))), "a");
        travel.advanceFrame(.45, held(RIGHT).withManualStepTiming(quick));
        assertEquals("b", travel.map().id());
        assertEquals(t(0, 1), travel.movement().position("player"));
        assertNull(travel.movement().process("player"));
    }

    @Test
    void fastArrivalDoesNotAccelerateScriptedPlayerMovementOrIgnoreBlockedInput() {
        var r = runtime(event("scene", "gate", LockScope.ALL, Repeat.ONCE, Eligibility.PLAYER,
            new MoveActor("player", RIGHT, 1)));
        var quick = new MovementConfig(.1);
        r.advanceFrame(.3, new RuntimeCoordinator.Input(null, RIGHT, false, false, List.of(), false, true)
            .withManualStepTiming(quick));
        assertEquals(t(0, 1), r.movement().position("player"));
        r.advanceFrame(.12, held(RIGHT).withManualStepTiming(quick));
        assertEquals(t(1, 1), r.movement().position("player"));
        assertEquals(.2, r.movement().process("player").durationSeconds());
    }
}
