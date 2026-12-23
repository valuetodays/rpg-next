package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static com.valuetodays.rpgnext.core.event.EventScheduler.*;
import static org.junit.jupiter.api.Assertions.*;

class NpcRoutinePriorityTest {
    private static final RuntimeCoordinator.Input NONE = RuntimeCoordinator.Input.NONE;
    private static final RuntimeCoordinator.Input INTERACT = new RuntimeCoordinator.Input(null, null, true, false, List.of());
    private static final RuntimeCoordinator.Input CONFIRM = new RuntimeCoordinator.Input(null, null, false, true, List.of());
    private static final RuntimeCoordinator.Input CANCEL = new RuntimeCoordinator.Input(null, null, false, false, List.of(), true);

    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static NpcRoutine routine(NpcRoutine.Step... steps) {
        return new NpcRoutine(List.of(steps));
    }

    private static EventDefinition talk(LockScope lock, Action... actions) {
        return new EventDefinition("talk", List.of(new ActorInteraction("worker")), List.of(), List.of(actions),
            Eligibility.PLAYER, Repeat.ONCE, 0, lock);
    }

    private static EventMap map(TilePosition player, NpcRoutine routine, List<EventDefinition> events) {
        return new EventMap("a", new CollisionMap(new TileMap(7, 7, 32), Set.of()),
            player, Map.of("worker", t(2, 2)), Map.of(), events, Map.of(), Set.of(), Map.of("worker", routine));
    }

    private static RuntimeCoordinator runtime(EventMap map) {
        var r = new RuntimeCoordinator(new EventCatalog(Map.of(map.id(), map)), map.id());
        r.setConfig(new MovementConfig(.25));
        return r;
    }

    @Test void interactionWithArrivingActorSettlesThenPausesUntilDialogueFinishes() {
        var r = runtime(map(t(3, 3), routine(new NpcRoutine.Move(t(4, 2)), new NpcRoutine.Wait(.5)),
            List.of(talk(LockScope.PARTICIPANTS, new Say("worker", "Hello"), new SetFlag("talked", true)))));
        r.advanceFrame(.125, NONE);
        assertEquals("worker", r.movement().reservedBy(t(3, 2)));
        r.advanceFrame(.0625, INTERACT);
        assertEquals(Phase.SETTLING, r.activeEvent().phase());
        assertNull(r.dialogue());
        assertTrue(r.locked("worker"));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.0625, NONE);
        assertEquals(t(3, 2), r.movement().position("worker"));
        assertNotNull(r.dialogue());
        r.advanceFrame(2, NONE);
        assertEquals(t(3, 2), r.movement().position("worker"));
        assertTrue(r.movement().reservations().isEmpty());
        r.advanceFrame(.125, CONFIRM);
        assertTrue(r.progress().flags().get("talked"));
        assertEquals("worker", r.movement().reservedBy(t(4, 2)));
        assertFalse(r.locked("worker"));
    }

    @Test void departingActorDoesNotAllowRemoteConversationOrConsumeOnce() {
        var r = runtime(map(t(2, 3), routine(new NpcRoutine.Move(t(4, 2)), new NpcRoutine.Wait(.5)),
            List.of(talk(LockScope.PARTICIPANTS, new Say("worker", "Hello")))));
        r.advanceFrame(.125, NONE);
        r.advanceFrame(.125, INTERACT);
        assertNull(r.dialogue());
        assertNull(r.activeEvent());
        assertTrue(r.progress().completedOnce().isEmpty());
        assertTrue(r.history().stream().anyMatch(trace -> trace.state() == State.CANCELLED));
        assertEquals(t(3, 2), r.movement().position("worker"));
        r.advanceFrame(.25, NONE);
        assertEquals(t(4, 2), r.movement().position("worker"));
    }

    @Test void cancellationPreservesRemainingRoutineWaitAndReleasesLocks() {
        var r = runtime(map(t(2, 3), routine(new NpcRoutine.Wait(.5), new NpcRoutine.Move(t(4, 2))),
            List.of(talk(LockScope.ALL, new ConfirmChoice("Accept?"), new SetFlag("accepted", true)))));
        r.advanceFrame(.125, NONE);
        r.advanceFrame(3, INTERACT);
        assertNotNull(r.choicePrompt());
        assertEquals(t(2, 2), r.movement().position("worker"));
        r.advanceFrame(.125, CANCEL);
        assertFalse(r.locked("worker"));
        assertNull(r.activeEvent());
        assertTrue(r.progress().completedOnce().isEmpty());
        assertFalse(r.progress().flags().containsKey("accepted"));
        r.advanceFrame(.25, NONE);
        assertTrue(r.movement().reservations().isEmpty());
        r.advanceFrame(.125, NONE);
        assertEquals("worker", r.movement().reservedBy(t(3, 2)));
    }

    @Test void blockedSceneFailsWithoutConsumingOnceOrPreventingRoutineRecovery() {
        var r = runtime(map(t(2, 3), routine(new NpcRoutine.Wait(.5), new NpcRoutine.Move(t(4, 2))),
            List.of(talk(LockScope.ALL, new MoveActor("worker", UP, 1, 1), new SetFlag("done", true)))));
        r.advanceFrame(.125, NONE);
        r.advanceFrame(.125, INTERACT);
        assertNull(r.activeEvent());
        assertFalse(r.locked("worker"));
        assertTrue(r.history().stream().anyMatch(trace -> trace.state() == State.FAILED));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertEquals(t(2, 3), r.movement().position("player"));
        r.advanceFrame(.375, NONE);
        assertEquals("worker", r.movement().reservedBy(t(3, 2)));
    }

    @Test void sceneDisplacementResumesAbsoluteWaypointWithoutReturningByTeleport() {
        var r = runtime(map(t(2, 3), routine(new NpcRoutine.Wait(.5), new NpcRoutine.Move(t(4, 2)),
                new NpcRoutine.Wait(.5)),
            List.of(talk(LockScope.ALL, new MoveActor("worker", DOWN, 1, 1), new Say("worker", "Moved")))));
        r.advanceFrame(.125, NONE);
        r.advanceFrame(.25, INTERACT);
        assertEquals(t(2, 1), r.movement().position("worker"));
        assertNotNull(r.dialogue());
        r.advanceFrame(1, NONE);
        r.advanceFrame(.375, CONFIRM);
        assertEquals(t(2, 1), r.movement().position("worker"));
        r.advanceFrame(.75, NONE);
        assertEquals(t(4, 2), r.movement().position("worker"));
        assertTrue(r.canSnapshot());
    }

    @Test void participantsTransferWaitsForUnrelatedAcceptedRoutineStep() {
        var crossing = new EventDefinition("exit", List.of(new PositionTrigger(Transition.ENTER, "door")),
            List.of(), List.of(new TransferMap("b", t(1, 1))), Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS);
        var collision = new CollisionMap(new TileMap(8, 8, 32), Set.of());
        var source = new EventMap("a", collision, t(1, 1), Map.of("worker", t(4, 4)),
            Map.of("door", GridRegion.tile("door", t(2, 1))), List.of(crossing), Map.of(), Set.of(),
            Map.of("worker", routine(new NpcRoutine.Move(t(7, 4)), new NpcRoutine.Wait(.5))));
        var destination = new EventMap("b", collision, t(1, 1), Map.of(), Map.of(), List.of());
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("a", source, "b", destination)), "a");
        r.setConfig(new MovementConfig(.25));
        var old = r.movement();
        r.advanceFrame(.125, NONE);
        r.advanceFrame(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals("a", r.map().id());
        assertEquals(Phase.SETTLING, r.activeEvent().phase());
        assertEquals("worker", old.reservedBy(t(6, 4)));
        r.advanceFrame(.125, NONE);
        assertEquals(t(6, 4), old.position("worker"));
        assertTrue(old.reservations().isEmpty());
        assertEquals("b", r.map().id());
        assertEquals(t(1, 1), r.movement().position("player"));
        assertTrue(r.canSnapshot());
    }

    @Test void keepClearTilesAreAvoidedWhilePlayerAndSceneStillUseNormalMovement() {
        var collision = new CollisionMap(new TileMap(7, 7, 32), Set.of());
        var r = runtime(new EventMap("a", collision, t(3, 3), Map.of("worker", t(2, 2)), Map.of(),
            List.of(), Map.of(), Set.of(), Map.of("worker", routine(new NpcRoutine.Move(t(4, 2)),
                new NpcRoutine.Wait(.5))), Set.of(t(3, 2))));
        for (int i = 0; i < 16; i++) {
            r.advanceFrame(.0625, NONE);
            assertNotEquals(t(3, 2), r.movement().position("worker"));
            assertNull(r.movement().reservedBy(t(3, 2)));
        }
        assertEquals(t(4, 2), r.movement().position("worker"));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(DOWN, null, false, false, List.of()));
        assertEquals(t(3, 2), r.movement().position("player"));
    }

    @Test void protectedWaypointsAndOtherActorAnchorsFailDuringCatalogValidation() {
        var collision = new CollisionMap(new TileMap(7, 7, 32), Set.of());
        for (var target : List.of(t(3, 2), t(4, 2))) {
            var map = new EventMap("a", collision, t(0, 0), Map.of("worker", t(2, 2), "other", t(4, 2)),
                Map.of(), List.of(), Map.of(), Set.of(),
                Map.of("worker", routine(new NpcRoutine.Move(target), new NpcRoutine.Wait(.5))), Set.of(t(3, 2)));
            assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", map)));
        }
        assertThrows(IllegalArgumentException.class, () -> new EventMap("a", collision, t(0, 0), Map.of(),
            Map.of(), List.of(), Map.of(), Set.of(), Map.of(), Set.of(t(99, 99))));
    }

    @Test void nonlockingInteractionWithRoutineActorUsesStableBoundary() {
        var r = runtime(map(t(3, 3), routine(new NpcRoutine.Move(t(4, 2)), new NpcRoutine.Wait(.5)),
            List.of(talk(LockScope.NONE, new SetFlag("talked", true)))));
        r.advanceFrame(.125, NONE);
        r.advanceFrame(.0625, INTERACT);
        assertEquals(Phase.SETTLING, r.activeEvent().phase());
        assertTrue(r.locked("player"));
        assertFalse(r.progress().flags().containsKey("talked"));
        r.advanceFrame(.0625, NONE);
        assertTrue(r.progress().flags().get("talked"));
        assertFalse(r.locked("player"));
    }
}
