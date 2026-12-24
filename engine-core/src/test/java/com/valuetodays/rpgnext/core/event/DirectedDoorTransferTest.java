package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class DirectedDoorTransferTest {
    private static final RuntimeCoordinator.Input NONE = RuntimeCoordinator.Input.NONE;
    private static final String NPC = "char_zz";

    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static TransferMap transfer(String target, TilePosition spawn, Direction facing) {
        return new TransferMap(target, spawn, null, false, false, facing);
    }

    private static EventDefinition door(String id, String region, Repeat repeat, TransferMap transfer) {
        return new EventDefinition(id, List.of(new PositionTrigger(Transition.ENTER, region)), List.of(),
            List.of(transfer), Eligibility.PLAYER, repeat, 0, LockScope.PARTICIPANTS);
    }

    private static EventMap map(String id, Map<String, GridRegion> regions, List<EventDefinition> events) {
        return new EventMap(id, new CollisionMap(new TileMap(8, 8, 32), Set.of()),
            t(1, 1), Map.of(), regions, events);
    }

    private static void step(RuntimeCoordinator runtime, Direction direction) {
        runtime.advanceFrame(0, NONE);
        runtime.advanceFrame(.25, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
    }

    private static void npcStep(RuntimeCoordinator runtime, Direction direction) {
        runtime.advanceFrame(.25, new RuntimeCoordinator.Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("worker", direction))));
    }

    private static RuntimeCoordinator runtime(EventCatalog catalog, String initial) {
        var runtime = new RuntimeCoordinator(catalog, initial);
        runtime.setConfig(new MovementConfig(.25));
        return runtime;
    }

    @Test void fourInwardDirectionsSurviveRestoreAndHeldReverseRequiresFreshPress() {
        var arrival = t(3, 3);
        for (var reverse : Map.of(UP, DOWN, DOWN, UP, LEFT, RIGHT, RIGHT, LEFT).entrySet()) {
            Direction inward = reverse.getKey();
            Direction outward = reverse.getValue();
            var gate = switch (outward) {
                case UP -> t(3, 4);
                case DOWN -> t(3, 2);
                case LEFT -> t(2, 3);
                case RIGHT -> t(4, 3);
            };
            var a = map("a", Map.of("gate", GridRegion.tile("gate", t(2, 1))),
                List.of(door("out", "gate", Repeat.REPEATABLE, transfer("b", arrival, inward))));
            var b = map("b", Map.of("back", GridRegion.tile("back", gate)),
                List.of(door("back", "back", Repeat.REPEATABLE, transfer("a", t(1, 1), LEFT))));
            var catalog = new EventCatalog(Map.of("a", a, "b", b));
            var runtime = runtime(catalog, "a");
            step(runtime, RIGHT);
            assertEquals("b", runtime.map().id());
            assertEquals(arrival, runtime.movement().position("player"));
            assertEquals(inward, runtime.facing("player"));
            long load = runtime.mapLoadId();
            var held = new RuntimeCoordinator.Input(null, outward, false, false, List.of());
            runtime.advanceFrame(1, held);
            assertEquals(load, runtime.mapLoadId());
            assertEquals(arrival, runtime.movement().position("player"));
            assertEquals(inward, runtime.facing("player"));
            var saved = runtime.snapshot();
            runtime = RuntimeCoordinator.restore(catalog, saved);
            runtime.setConfig(new MovementConfig(.25));
            assertEquals(saved, runtime.snapshot());
            runtime.advanceFrame(1, held);
            assertEquals("b", runtime.map().id());
            assertEquals(inward, runtime.facing("player"));
            step(runtime, outward);
            assertEquals("a", runtime.map().id());
            assertEquals(t(1, 1), runtime.movement().position("player"));
            assertEquals(LEFT, runtime.facing("player"));
        }
    }

    @Test void occupiedLandingFailsWithoutMovingNpcOrConsumingOnceAndRealAlternateRouteAllowsRetry() {
        var blocked = t(3, 3);
        var a = map("a", Map.of("gate", GridRegion.tile("gate", t(2, 1)),
            "alternate", GridRegion.tile("alternate", t(2, 2))), List.of(
            door("primary", "gate", Repeat.ONCE, transfer("b", blocked, UP)),
            door("alternative", "alternate", Repeat.REPEATABLE, transfer("b", t(3, 2), RIGHT))));
        var b = new EventMap("b", new CollisionMap(new TileMap(8, 8, 32), Set.of()),
            t(1, 1), Map.of("worker", t(4, 3)), Map.of("gate", GridRegion.tile("gate", t(2, 1))),
            List.of(door("back", "gate", Repeat.REPEATABLE, transfer("a", t(1, 1), LEFT))),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("worker", new WorldNpc.Slot(NPC, true)));
        var catalog = new EventCatalog(Map.of("a", a, "b", b));
        var runtime = runtime(catalog, "b");
        npcStep(runtime, LEFT);
        assertEquals(blocked, runtime.movement().position("worker"));
        step(runtime, RIGHT);
        assertEquals("a", runtime.map().id());
        var blocker = runtime.snapshot().worldNpcs().get(NPC);
        assertEquals(blocked, blocker.tile());
        long load = runtime.mapLoadId();
        step(runtime, RIGHT);
        assertEquals(load, runtime.mapLoadId());
        assertEquals("a", runtime.map().id());
        assertEquals(t(2, 1), runtime.movement().position("player"));
        assertTrue(runtime.progress().completedOnce().isEmpty());
        assertFalse(runtime.locked("player"));
        assertTrue(runtime.history().stream().anyMatch(trace -> trace.outcome() == EventScheduler.Outcome.FAILED
            && trace.detail().contains("Door arrival occupied")));
        assertEquals(blocker, runtime.snapshot().worldNpcs().get(NPC));
        var saved = runtime.snapshot();
        runtime = RuntimeCoordinator.restore(catalog, saved);
        runtime.setConfig(new MovementConfig(.25));
        assertEquals(saved, runtime.snapshot());
        step(runtime, UP);
        assertEquals("b", runtime.map().id());
        assertEquals(t(3, 2), runtime.movement().position("player"));
        assertEquals(blocked, runtime.movement().position("worker"));
        npcStep(runtime, RIGHT);
        assertEquals(t(4, 3), runtime.movement().position("worker"));
        step(runtime, LEFT);
        step(runtime, DOWN);
        assertEquals("a", runtime.map().id());
        step(runtime, RIGHT);
        assertEquals("b", runtime.map().id());
        assertEquals(blocked, runtime.movement().position("player"));
        assertEquals(UP, runtime.facing("player"));
        assertEquals(t(4, 3), runtime.movement().position("worker"));
        assertTrue(runtime.progress().completedOnce().contains(new GameProgress.EventKey("a", "primary")));
        assertEquals("b", runtime.snapshot().worldNpcs().get(NPC).mapId());
    }

    @Test void directedDoorsRejectScriptContinuationSideEffectsWallAndMultipleTiles() {
        var transfer = transfer("b", t(3, 3), UP);
        assertThrows(IllegalArgumentException.class, () -> new TransferMap("b", t(3, 3), "scene", false, false, UP));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad",
            List.of(new PositionTrigger(Transition.ENTER, "gate")), List.of(),
            List.of(new SetFlag("partial", true), transfer), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad",
            List.of(new RegionInteraction("gate")), List.of(), List.of(transfer),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL));
        var b = map("b", Map.of(), List.of());
        for (var tiles : List.of(Set.of(t(2, 1)), Set.of(t(2, 1), t(2, 2)))) {
            var walls = tiles.size() == 1 ? tiles : Set.<TilePosition>of();
            var a = new EventMap("a", new CollisionMap(new TileMap(8, 8, 32), walls), t(1, 1), Map.of(),
                Map.of("gate", new GridRegion("gate", tiles)),
                List.of(door("out", "gate", Repeat.REPEATABLE, transfer)));
            assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", a, "b", b)));
        }
    }
}
