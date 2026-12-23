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

class WorldNpcPersistenceTest {
    @TempDir Path directory;
    private static final String ID = "char_zz";
    private static final RuntimeCoordinator.Input NONE = RuntimeCoordinator.Input.NONE;

    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static EventDefinition exit(String dest) {
        return new EventDefinition("exit", List.of(new PositionTrigger(Transition.ENTER, "door")), List.of(),
            List.of(new TransferMap(dest, t(1, 1))), Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS);
    }

    private static EventMap map(String id, String slot, boolean home, String dest) {
        var loop = new NpcRoutine(List.of(new NpcRoutine.Move(t(4, 2)), new NpcRoutine.Face(LEFT),
            new NpcRoutine.Wait(1), new NpcRoutine.Move(t(2, 2)), new NpcRoutine.Wait(.5)));
        return new EventMap(id, new CollisionMap(new TileMap(7, 7, 32), Set.of()),
            t(1, 1), Map.of(slot, t(2, 2)), Map.of("door", GridRegion.tile("door", t(2, 1))),
            List.of(exit(dest)), Map.of(), Set.of(), Map.of(slot, loop), Set.of(),
            Map.of(slot, new WorldNpc.Slot(ID, home)));
    }

    private static EventCatalog catalog() {
        return new EventCatalog(Map.of("a", map("a", "worker", true, "b"), "b", map("b", "visitor", false, "a")));
    }

    private static RuntimeCoordinator runtime(EventCatalog catalog) {
        var r = new RuntimeCoordinator(catalog, "a");
        r.setConfig(new MovementConfig(.25));
        return r;
    }

    private RuntimeCoordinator.Snapshot disk(RuntimeCoordinator.Snapshot snapshot) throws Exception {
        var save = new GameSave(snapshot, Map.of("char_a", new GameSave.Person(0, Attributes.ZERO, 1, 0,
            Set.of(), Map.of())), new Inventory(Map.of()), 0);
        var path = directory.resolve("world.sav");
        SaveFile.write(path, save);
        assertEquals(save, SaveFile.read(path));
        return SaveFile.read(path).world();
    }

    @Test void oneIdentityRemainsAtActualHomePositionAndRoutineTimeAcrossPlayerTravelAndDisk() throws Exception {
        var catalog = catalog();
        var r = runtime(catalog);
        r.advanceFrame(.625, NONE);
        assertEquals(t(4, 2), r.movement().position("worker"));
        assertEquals(LEFT, r.facing("worker"));
        r.advanceFrame(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals("b", r.map().id());
        assertFalse(r.movement().positions().containsKey("visitor"));
        var state = r.snapshot().worldNpcs().get(ID);
        assertEquals("a", state.mapId());
        assertEquals(t(4, 2), state.tile());
        assertEquals(new NpcRoutine.CursorState(3, .625), state.cursor());
        r.advanceFrame(5, NONE);
        assertEquals(state, r.snapshot().worldNpcs().get(ID));
        var restored = RuntimeCoordinator.restore(catalog, disk(r.snapshot()));
        restored.setConfig(new MovementConfig(.25));
        restored.advanceFrame(0, NONE);
        restored.advanceFrame(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals("a", restored.map().id());
        assertEquals(t(4, 2), restored.movement().position("worker"));
        assertEquals(LEFT, restored.facing("worker"));
        assertEquals(state, restored.snapshot().worldNpcs().get(ID));
        restored.advanceFrame(.625, NONE);
        assertTrue(restored.movement().reservations().isEmpty());
        restored.advanceFrame(.125, NONE);
        assertEquals("worker", restored.movement().reservedBy(t(3, 2)));
    }

    @Test void blockedAppearanceCanSaveAndReappearWithoutDisplacingPlayer() throws Exception {
        var catalog = catalog();
        var r = runtime(catalog);
        r.advanceFrame(.625, NONE);
        r.resetMap("a", t(4, 2));
        assertFalse(r.movement().positions().containsKey("worker"));
        assertEquals(t(4, 2), r.movement().position("player"));
        assertTrue(r.canSnapshot());
        var saved = disk(r.snapshot());
        var restored = RuntimeCoordinator.restore(catalog, saved);
        restored.setConfig(new MovementConfig(.25));
        assertFalse(restored.movement().positions().containsKey("worker"));
        restored.advanceFrame(0, NONE);
        restored.advanceFrame(.25, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        assertEquals(t(4, 3), restored.movement().position("player"));
        assertEquals(t(4, 2), restored.movement().position("worker"));
        assertEquals(LEFT, restored.facing("worker"));
        assertEquals(saved.worldNpcs().get(ID), restored.snapshot().worldNpcs().get(ID));
    }

    @Test void rejectsMissingOrDuplicateHomesAndConflictingPlayableIdentity() {
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of(
            "a", map("a", "worker", true, "b"), "b", map("b", "visitor", true, "a"))));
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of(
            "a", map("a", "worker", false, "b"), "b", map("b", "visitor", false, "a"))));
        assertThrows(IllegalArgumentException.class, () -> new WorldNpc.Slot("worker", true));
        assertThrows(IllegalArgumentException.class, () -> new SceneActorIdentities(Map.of("worker", "char_a"))
            .validateCatalog(catalog()));
        assertFalse(runtime(catalog()).canRepresentLeader(ID));
    }

    @Test void rejectsTamperedStateAndCursorBeforeExposingWorld() {
        var catalog = catalog();
        var saved = runtime(catalog).snapshot();
        for (var invalid : List.of(
            new WorldNpc.State("missing", t(2, 2), DOWN, NpcRoutine.CursorState.START),
            new WorldNpc.State("a", t(99, 99), DOWN, NpcRoutine.CursorState.START),
            new WorldNpc.State("a", t(3, 2), DOWN, NpcRoutine.CursorState.START),
            new WorldNpc.State("b", t(2, 2), DOWN, NpcRoutine.CursorState.START),
            new WorldNpc.State("a", t(2, 2), UP, NpcRoutine.CursorState.START),
            new WorldNpc.State("a", t(2, 2), DOWN, new NpcRoutine.CursorState(63, 0)))) {
            var tampered = new RuntimeCoordinator.Snapshot(saved.mapId(), saved.positions(), saved.facing(), saved.flags(),
                saved.completedOnce(), saved.completedPerLoad(), Map.of(ID, invalid), saved.localRoutines());
            assertThrows(IllegalArgumentException.class, () -> RuntimeCoordinator.restore(catalog, tampered), invalid.toString());
        }
        assertThrows(IllegalArgumentException.class, () -> RuntimeCoordinator.restore(catalog,
            new RuntimeCoordinator.Snapshot(saved.mapId(), saved.positions(), saved.facing(), saved.flags(),
                saved.completedOnce(), saved.completedPerLoad())));
        assertThrows(IllegalArgumentException.class, () -> new NpcRoutine.CursorState(0, Double.NaN));
    }
}
