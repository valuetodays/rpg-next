package com.valuetodays.rpgnext.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.GridMovement.ObstacleChangeStatus.*;
import static com.valuetodays.rpgnext.core.MovementResult.*;
import static org.junit.jupiter.api.Assertions.*;

class DynamicObstaclesTest {
    private static TilePosition tile(int x, int y) {
        return new TilePosition(x, y);
    }

    private static CollisionMap map() {
        return new CollisionMap(new TileMap(8, 6, 32), Set.of(tile(7, 1)));
    }

    private static DynamicObstacles.Group gate() {
        return new DynamicObstacles.Group("gate", List.of(tile(2, 1), tile(2, 2)), "gate_open", false);
    }

    private static DynamicObstacles.Group barrier() {
        return new DynamicObstacles.Group("barrier", List.of(tile(5, 1)), "barrier_closed", true);
    }

    private static GridMovement movement(Map<String, Boolean> flags, Map<String, TilePosition> actors) {
        return new GridMovement(new DynamicObstacles(map(), List.of(gate(), barrier())), actors,
            id -> flags.getOrDefault(id, false));
    }

    // Models the future caller's immediate commit, not a second obstacle state.
    private static void commit(Map<String, Boolean> flags, GridMovement.ObstacleChange change) {
        assertEquals(PREPARED, change.status());
        flags.put(change.flag(), change.value());
    }

    @Test void definitionsAreImmutableAndRejectConflicts() {
        var cells = new ArrayList<>(gate().tiles());
        var group = new DynamicObstacles.Group("gate", cells, "gate_open", false);
        cells.clear();
        var groups = new ArrayList<>(List.of(group, barrier()));
        var catalog = new DynamicObstacles(map(), groups);
        groups.clear();
        assertEquals(2, catalog.groups().size());
        assertEquals(gate(), catalog.group("gate"));
        assertThrows(UnsupportedOperationException.class, () -> catalog.groups().clear());
        assertThrows(UnsupportedOperationException.class, () -> group.tiles().clear());
        assertThrows(IllegalArgumentException.class, () -> catalog.group("unknown"));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles.Group(
            "", List.of(tile(1, 1)), "flag", false));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles.Group(
            "empty", List.of(), "flag", false));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles.Group(
            "duplicate", List.of(tile(1, 1), tile(1, 1)), "flag", false));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles(map(), List.of(gate(), gate())));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles(map(), List.of(gate(),
            new DynamicObstacles.Group("other", List.of(tile(3, 1)), "gate_open", true))));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles(map(), List.of(gate(),
            new DynamicObstacles.Group("other", List.of(tile(2, 2)), "other_flag", true))));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles(map(), List.of(
            new DynamicObstacles.Group("wall", List.of(tile(7, 1)), "flag", true))));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles(map(), List.of(
            new DynamicObstacles.Group("outside", List.of(tile(8, 1)), "flag", true))));
    }

    @Test void definitionLimitsAreInclusive() {
        var bigMap = new CollisionMap(new TileMap(65, 2, 32), Set.of());
        var cells = new ArrayList<TilePosition>();
        var groups = new ArrayList<DynamicObstacles.Group>();
        for (int x = 0; x < 64; x++) {
            cells.add(tile(x, 0));
            groups.add(new DynamicObstacles.Group("g" + x, List.of(tile(x, 1)), "f" + x, false));
        }
        assertEquals(64, new DynamicObstacles.Group("wide", cells, "wide_flag", true).tiles().size());
        assertEquals(64, new DynamicObstacles(bigMap, groups).groups().size());
        cells.add(tile(64, 0));
        groups.add(new DynamicObstacles.Group("extra", List.of(tile(64, 1)), "extra_flag", true));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles.Group("wide", cells, "flag", true));
        assertThrows(IllegalArgumentException.class, () -> new DynamicObstacles(bigMap, groups));
    }

    @Test void defaultPolarityAndLiveFlagProjectionPreserveStaticCollision() {
        var flags = new HashMap<String, Boolean>();
        var move = movement(flags, Map.of("p", tile(1, 1), "n", tile(1, 2), "w", tile(6, 1)));
        assertTrue(move.obstacleBlocked("gate"));
        assertFalse(move.obstacleBlocked("barrier"));
        assertFalse(move.isWalkable(tile(2, 1)));
        assertFalse(move.isWalkable(tile(2, 2)));
        assertTrue(move.isWalkable(tile(5, 1)));
        assertEquals(DYNAMIC_BLOCKED, move.move("p", RIGHT).result());
        assertEquals(DYNAMIC_BLOCKED, move.move("n", RIGHT).result());
        assertEquals(Map.of(), move.reservations());
        assertEquals(tile(1, 1), move.position("p"));
        var opening = move.prepareObstacleChange("gate", false);
        assertEquals(PREPARED, opening.status());
        assertTrue(move.obstacleBlocked("gate"));
        commit(flags, opening);
        assertTrue(move.isWalkable(tile(2, 1)));
        assertTrue(move.isWalkable(tile(2, 2)));
        assertEquals(STATIC_BLOCKED, move.move("w", RIGHT).result());
        assertFalse(move.isWalkable(tile(7, 1)));
        assertFalse(move.isWalkable(tile(8, 1)));
        commit(flags, move.prepareObstacleChange("barrier", true));
        assertFalse(move.isWalkable(tile(5, 1)));
        assertEquals(DYNAMIC_BLOCKED, move.move("w", LEFT).result());
        commit(flags, move.prepareObstacleChange("barrier", false));
        assertTrue(move.isWalkable(tile(5, 1)));
        assertEquals(ACCEPTED, move.move("p", RIGHT).result());
        assertEquals(ACCEPTED, move.move("n", RIGHT).result());
        assertEquals(2, move.advanceToNextCompletion(.2).completions().size());
    }

    @Test void closingRejectsOccupantAndMovingOriginUntilEntireGroupIsClear() {
        var flags = new HashMap<>(Map.of("gate_open", true));
        var move = movement(flags, Map.of("p", tile(0, 0), "npc", tile(2, 2)));
        var blocked = move.prepareObstacleChange("gate", true);
        assertEquals(OCCUPIED, blocked.status());
        assertEquals(tile(2, 2), blocked.blockingTile());
        assertEquals("npc", blocked.blockingEntity());
        assertFalse(move.obstacleBlocked("gate"));
        assertEquals(ACCEPTED, move.move("npc", RIGHT).result());
        assertEquals(OCCUPIED, move.prepareObstacleChange("gate", true).status());
        move.advanceToNextCompletion(.1);
        assertEquals(OCCUPIED, move.prepareObstacleChange("gate", true).status());
        move.advanceToNextCompletion(.1);
        assertEquals(tile(3, 2), move.position("npc"));
        commit(flags, move.prepareObstacleChange("gate", true));
        assertTrue(move.obstacleBlocked("gate"));
        assertEquals(DYNAMIC_BLOCKED, move.move("npc", LEFT).result());
        assertEquals(UNCHANGED, move.prepareObstacleChange("gate", true).status());
    }

    @Test void closingRejectsReservedGoalWithoutMutatingTheMove() {
        var flags = new HashMap<>(Map.of("gate_open", true));
        var move = movement(flags, Map.of("npc", tile(1, 2)));
        assertEquals(ACCEPTED, move.move("npc", RIGHT).result());
        var blocked = move.prepareObstacleChange("gate", true);
        assertEquals(RESERVED, blocked.status());
        assertEquals(tile(2, 2), blocked.blockingTile());
        assertEquals("npc", blocked.blockingEntity());
        assertEquals("npc", move.reservedBy(tile(2, 2)));
        assertFalse(move.obstacleBlocked("gate"));
        move.advanceToNextCompletion(.2);
        assertEquals(OCCUPIED, move.prepareObstacleChange("gate", true).status());
        assertEquals(ACCEPTED, move.move("npc", RIGHT).result());
        move.advanceToNextCompletion(.2);
        commit(flags, move.prepareObstacleChange("gate", true));
        assertTrue(move.obstacleBlocked("gate"));
        assertTrue(move.reservations().isEmpty());
    }

    @Test void initialAndRuntimeActorPlacementRespectEffectiveTerrain() {
        var flags = new HashMap<String, Boolean>();
        assertThrows(IllegalArgumentException.class, () -> movement(flags, Map.of("npc", tile(2, 1))));
        var move = movement(flags, Map.of("p", tile(1, 1)));
        assertFalse(move.tryAddIdleActor("npc", tile(2, 1)));
        assertThrows(IllegalArgumentException.class, () -> move.tryAddIdleActor("p", tile(2, 1)));
        assertThrows(IllegalArgumentException.class, () -> move.tryAddIdleActor("npc", tile(7, 1)));
        assertThrows(IllegalArgumentException.class, () -> move.tryAddIdleActor("npc", tile(8, 1)));
        assertEquals(Map.of("p", tile(1, 1)), move.positions());
        commit(flags, move.prepareObstacleChange("gate", false));
        assertTrue(move.tryAddIdleActor("npc", tile(2, 1)));
        assertEquals(ENTITY_BLOCKED, move.move("p", RIGHT).result());
        assertFalse(move.tryAddIdleActor("other", tile(2, 1)));
        move.removeIdleActor("npc");
        commit(flags, move.prepareObstacleChange("gate", true));
        assertFalse(move.tryAddIdleActor("npc", tile(2, 1)));
        assertEquals(Map.of("p", tile(1, 1)), move.positions());
    }

    @Test void noOpAndLegacyConstructionWithoutObstacles() {
        var flags = new HashMap<String, Boolean>();
        var move = movement(flags, Map.of("p", tile(1, 1)));
        assertEquals(UNCHANGED, move.prepareObstacleChange("gate", true).status());
        assertEquals(UNCHANGED, move.prepareObstacleChange("barrier", false).status());
        assertTrue(flags.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> move.prepareObstacleChange("unknown", false));
        var legacy = new GridMovement(map(), Map.of("p", tile(1, 1)));
        assertTrue(legacy.isWalkable(tile(2, 1)));
        assertEquals(ACCEPTED, legacy.move("p", RIGHT).result());
        assertEquals(SUCCESS, legacy.advanceToNextCompletion(.2).completions().getFirst().result());
        assertEquals(tile(2, 1), legacy.position("p"));
    }
}
