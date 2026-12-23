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
import static org.junit.jupiter.api.Assertions.*;

class NpcRoutineTest {
    private static final RuntimeCoordinator.Input NONE = RuntimeCoordinator.Input.NONE;

    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static NpcRoutine loop() {
        return new NpcRoutine(List.of(new NpcRoutine.Face(UP), new NpcRoutine.Wait(.25),
            new NpcRoutine.Move(t(4, 2)), new NpcRoutine.Face(LEFT), new NpcRoutine.Wait(.5),
            new NpcRoutine.Move(t(2, 2)), new NpcRoutine.Wait(.25)));
    }

    private static EventCatalog catalog(TilePosition player, Map<String, NpcRoutine> routines) {
        var event = new EventDefinition("incidental", List.of(new PositionTrigger(Transition.ENTER, "gate")),
            List.of(), List.of(new SetFlag("incidental", true)), Eligibility.ALL, Repeat.ONCE, 0, LockScope.NONE);
        var map = new EventMap("a", new CollisionMap(new TileMap(7, 7, 32), Set.of(t(0, 3))),
            player, Map.of("worker", t(2, 2)), Map.of("gate", GridRegion.tile("gate", t(3, 2))),
            List.of(event), Map.of(), Set.of(), routines);
        return new EventCatalog(Map.of("a", map));
    }

    private static RuntimeCoordinator runtime(EventCatalog catalog) {
        var r = new RuntimeCoordinator(catalog, "a");
        r.movement().setConfig(new MovementConfig(.25));
        return r;
    }

    @Test void cyclesWithAbsoluteWaypointsFacingAndWaitWithoutAdmittingStoryTrigger() {
        var r = runtime(catalog(t(0, 0), Map.of("worker", loop())));
        r.advanceFrame(.125, NONE);
        assertEquals(UP, r.facing("worker"));
        assertEquals(t(2, 2), r.movement().position("worker"));
        assertTrue(r.movement().reservations().isEmpty());
        r.advanceFrame(.25, NONE);
        assertEquals("worker", r.movement().reservedBy(t(3, 2)));
        assertFalse(r.canSnapshot());
        r.advanceFrame(.5, NONE);
        assertEquals(t(4, 2), r.movement().position("worker"));
        assertEquals(LEFT, r.facing("worker"));
        assertTrue(r.canSnapshot());
        r.advanceFrame(.875, NONE);
        assertEquals(t(2, 2), r.movement().position("worker"));
        r.advanceFrame(.375, NONE);
        assertEquals(UP, r.facing("worker"));
        assertFalse(r.progress().flags().containsKey("incidental"));
        assertTrue(r.history().isEmpty());
    }

    @Test void sameLogicalTimeProducesSameMovementAndFacingAcrossFramePartitions() {
        var catalog = catalog(t(0, 0), Map.of("worker", loop()));
        var whole = runtime(catalog);
        var split = runtime(catalog);
        whole.advanceFrame(4.125, NONE);
        for (int i = 0; i < 33; i++) {
            split.advanceFrame(.125, NONE);
        }
        assertEquals(whole.movement().positions(), split.movement().positions());
        assertEquals(whole.movement().reservations(), split.movement().reservations());
        assertEquals(whole.movement().process("worker"), split.movement().process("worker"));
        assertEquals(whole.facing("worker"), split.facing("worker"));
    }

    @Test void occupiedWaypointWaitsWithoutDisplacingPlayerThenRetries() {
        var routine = new NpcRoutine(List.of(new NpcRoutine.Move(t(3, 2)), new NpcRoutine.Wait(.5)));
        var r = runtime(catalog(t(3, 2), Map.of("worker", routine)));
        r.advanceFrame(.125, NONE);
        assertEquals(t(3, 2), r.movement().position("player"));
        assertEquals(t(2, 2), r.movement().position("worker"));
        assertTrue(r.movement().reservations().isEmpty());
        r.advanceFrame(.25, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        r.advanceFrame(.5, NONE);
        assertEquals(t(3, 3), r.movement().position("player"));
        assertEquals(t(3, 2), r.movement().position("worker"));
    }

    @Test void staticDefaultAndCurrentSnapshotPreservePositionsAndFacing() {
        var staticNpc = runtime(catalog(t(0, 0), Map.of()));
        staticNpc.advanceFrame(10, NONE);
        assertEquals(t(2, 2), staticNpc.movement().position("worker"));
        assertTrue(staticNpc.movement().reservations().isEmpty());
        var catalog = catalog(t(0, 0), Map.of("worker", loop()));
        var r = runtime(catalog);
        r.advanceFrame(.875, NONE);
        var saved = r.snapshot();
        var restored = RuntimeCoordinator.restore(catalog, saved);
        assertEquals(saved.positions(), restored.movement().positions());
        assertEquals(LEFT, restored.facing("worker"));
        restored.advanceFrame(.125, NONE);
        assertEquals(t(4, 2), restored.movement().position("worker"));
        assertEquals(LEFT, restored.facing("worker"));
        assertTrue(restored.movement().reservations().isEmpty());
        assertEquals(new NpcRoutine.CursorState(5, .25), restored.snapshot().localRoutines().get("worker"));
    }

    @Test void rejectsInvalidRoutineDefinitionsAndReferences() {
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine(List.of(new NpcRoutine.Face(LEFT))));
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine.Wait(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine.Wait(.001));
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine.Wait(61));
        assertThrows(IllegalArgumentException.class, () -> catalog(t(0, 0), Map.of("unknown", loop())));
        var blocked = new NpcRoutine(List.of(new NpcRoutine.Move(t(0, 3)), new NpcRoutine.Wait(.5)));
        assertThrows(IllegalArgumentException.class, () -> catalog(t(0, 0), Map.of("worker", blocked)));
    }
}
