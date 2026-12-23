package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class InnKitchenPrototypeTest {
    @TempDir Path directory;

    private static InputStream fixture(String name) {
        var input = InnKitchenPrototypeTest.class.getResourceAsStream("/fixtures/f06-01/" + name);
        assertNotNull(input, name);
        return input;
    }

    @Test void serviceAccessPreservesTheHallAndKitchenWorkingSpace() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        TiledBlockoutMap original;
        try (var input = fixture("inn.tmj")) {
            original = TiledBlockoutMap.load(input);
        }
        var hall = bundle.maps().map("M02");
        var kitchen = bundle.maps().map("M07");
        var existingActors = new java.util.HashMap<>(hall.actors());
        assertEquals(new TilePosition(18, 10), existingActors.remove("waiter"));
        assertEquals(original.actors(), existingActors);
        assertEquals(original.spawns().get("player"), hall.spawns().get("player"));
        for (int y = 0; y < original.height(); y++) {
            for (int x = 0; x < original.width(); x++) {
                var tile = new TilePosition(x, y);
                assertEquals(original.collision().isWalkable(tile), hall.collision().isWalkable(tile));
            }
        }
        var door = new TilePosition(19, 14);
        // Both sides of the existing counter and all dining areas remain reachable.
        for (var target : List.of(new TilePosition(14, 11), new TilePosition(20, 11),
            new TilePosition(2, 7), new TilePosition(10, 8), new TilePosition(15, 7))) {
            assertReachable(hall, door, target);
        }
        for (var target : List.of(new TilePosition(3, 6), new TilePosition(6, 7),
            new TilePosition(8, 7), new TilePosition(4, 4), new TilePosition(3, 2))) {
            assertReachable(kitchen, kitchen.spawns().get("player"), target);
        }
        assertFalse(kitchen.collision().isWalkable(new TilePosition(2, 8)), "Stove");
        assertFalse(kitchen.collision().isWalkable(new TilePosition(4, 5)), "Chopping table");
        assertTrue(bundle.manifest().maps().containsKey("M07"));
        assertEquals(new TilePosition(10, 2), kitchen.actors().get("innkeeper"));
        assertReachable(hall, new TilePosition(17, 12), new TilePosition(19, 13));
        assertReachable(kitchen, new TilePosition(10, 2), new TilePosition(9, 3));
    }

    @Test void playerCanEnterSaveRestoreAndReturnWithoutPortalBounce() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var game = GameSession.forChapter(bundle.base(), bundle.chapter());
        game.newGame();
        game.runtime().resetMap("M02", new TilePosition(20, 14));
        holdAcrossPortal(game, Direction.LEFT);
        assertEquals("M07", game.runtime().map().id());
        assertEquals(new TilePosition(9, 2), game.runtime().movement().position("player"));
        assertFalse(game.runtime().movement().positions().containsKey("innkeeper"));
        var saved = game.snapshot();
        assertEquals("M02", saved.world().worldNpcs().get("char_e").mapId());
        Path savePath = directory.resolve("kitchen.sav");
        SaveFile.write(savePath, saved);
        var reloaded = GameSession.forChapter(bundle.base(), bundle.chapter());
        reloaded.restore(SaveFile.read(savePath));
        assertEquals(saved, reloaded.snapshot());
        holdAcrossPortal(reloaded, Direction.DOWN);
        assertEquals("M02", reloaded.runtime().map().id());
        assertEquals(new TilePosition(20, 14), reloaded.runtime().movement().position("player"));
        assertEquals(saved.world().flags(), reloaded.snapshot().world().flags());
    }


    @Test void waiterCrossesAndReturnsInRealContentWithoutMovingPlayer() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var game = GameSession.forChapter(bundle.base(), bundle.chapter());
        game.newGame();
        game.runtime().resetMap("M02", new TilePosition(10, 2));
        game.runtime().setConfig(new MovementConfig(0.01));
        awaitWaiterMap(game, "M07");
        assertEquals("M02", game.runtime().map().id());
        assertEquals(new TilePosition(10, 2), game.runtime().movement().position("player"));
        assertFalse(game.runtime().movement().positions().containsKey("waiter"));
        var saved = game.snapshot();
        assertEquals(new TilePosition(8, 2), saved.world().worldNpcs().get("char_f").tile());
        Path save = directory.resolve("waiter-away.sav");
        SaveFile.write(save, saved);
        var restored = GameSession.forChapter(bundle.base(), bundle.chapter());
        restored.restore(SaveFile.read(save));
        assertEquals(saved, restored.snapshot());
        restored.runtime().setConfig(new MovementConfig(0.01));
        awaitWaiterMap(restored, "M02");
        assertNotNull(restored.runtime().movement().position("waiter"));
        assertEquals(new TilePosition(10, 2), restored.runtime().movement().position("player"));
        assertEquals(saved.world().flags(), restored.snapshot().world().flags());
    }

    @Test void blockedWaiterReturnSurvivesSaveAndResumesWithoutPushingPlayer() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var game = GameSession.forChapter(bundle.base(), bundle.chapter());
        game.newGame();
        game.runtime().resetMap("M02", new TilePosition(17, 14));
        game.runtime().setConfig(new MovementConfig(0.01));
        // The protected story targets around the counter leave (17,14) on the only route.
        // Keep it occupied past WAIT:4 and verify the waiter is retrying CROSS in the hall.
        for (int frame = 0; frame < 120; frame++) {
            game.update(0.05, RuntimeCoordinator.Input.NONE);
        }
        assertTrue(game.canSave());
        var departure = game.snapshot().world().worldNpcs().get("char_f");
        assertEquals("M02", departure.mapId());
        assertEquals(new TilePosition(18, 10), departure.tile());
        assertEquals(3, departure.cursor().index());
        assertEquals(new TilePosition(17, 14), game.runtime().movement().position("player"));

        tapInHall(game, Direction.DOWN);
        assertEquals(new TilePosition(17, 13), game.runtime().movement().position("player"));
        awaitWaiterMap(game, "M07");
        tapInHall(game, Direction.UP);
        assertEquals(new TilePosition(17, 14), game.runtime().movement().position("player"));
        tapInHall(game, Direction.RIGHT);
        var blockedTile = new TilePosition(18, 14);
        assertEquals(blockedTile, game.runtime().movement().position("player"));
        for (int frame = 0; frame < 140; frame++) {
            game.update(0.05, RuntimeCoordinator.Input.NONE);
        }
        assertTrue(game.canSave());
        var saved = game.snapshot();
        assertEquals("M07", saved.world().worldNpcs().get("char_f").mapId());
        assertEquals(new TilePosition(8, 2), saved.world().worldNpcs().get("char_f").tile());
        assertFalse(game.runtime().movement().positions().containsKey("waiter"));
        assertEquals(blockedTile, game.runtime().movement().position("player"));
        Path file = directory.resolve("blocked-waiter.sav");
        SaveFile.write(file, saved);
        var restored = GameSession.forChapter(bundle.base(), bundle.chapter());
        restored.restore(SaveFile.read(file));
        assertEquals(saved, restored.snapshot());
        tapInHall(restored, Direction.LEFT);
        awaitWaiterMap(restored, "M02");
        assertEquals(blockedTile, restored.runtime().movement().position("waiter"));
        assertEquals(new TilePosition(17, 14), restored.runtime().movement().position("player"));
        assertEquals(saved.world().worldNpcs().get("char_e"), restored.snapshot().world().worldNpcs().get("char_e"));
        assertEquals(saved.world().flags(), restored.snapshot().world().flags());
        assertEquals(saved.characters(), restored.snapshot().characters());
        assertEquals(saved.bag(), restored.snapshot().bag());
        assertEquals(saved.silver(), restored.snapshot().silver());
    }

    private static void awaitWaiterMap(GameSession game, String expected) {
        for (int frame = 0; frame < 1000; frame++) {
            if (game.canSave() && expected.equals(game.snapshot().world().worldNpcs().get("char_f").mapId())) {
                return;
            }
            game.update(0.05, RuntimeCoordinator.Input.NONE);
        }
        fail("Waiter did not reach " + expected);
    }

    private static void tapInHall(GameSession game, Direction direction) {
        game.runtime().setConfig(new MovementConfig(0.01));
        game.update(0, RuntimeCoordinator.Input.NONE);
        long load = game.runtime().mapLoadId();
        // A held direction would request another step on arrival within this same frame.
        game.update(0.05, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
        var arrival = game.runtime().movement().position("player");
        game.update(0.05, RuntimeCoordinator.Input.NONE);
        assertEquals(load, game.runtime().mapLoadId());
        assertEquals("M02", game.runtime().map().id());
        assertEquals(arrival, game.runtime().movement().position("player"));
    }

    private static void holdAcrossPortal(GameSession game, Direction direction) {
        game.runtime().setConfig(new MovementConfig(0.01));
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(0.05, new RuntimeCoordinator.Input(direction, direction, false, false, List.of()));
        long load = game.runtime().mapLoadId();
        var arrival = game.runtime().movement().position("player");
        game.update(0.05, new RuntimeCoordinator.Input(null, direction, false, false, List.of()));
        assertEquals(load, game.runtime().mapLoadId());
        assertEquals(arrival, game.runtime().movement().position("player"));
    }

    private static void assertReachable(TiledBlockoutMap map, TilePosition start, TilePosition end) {
        assertTrue(map.collision().isWalkable(start));
        assertTrue(map.collision().isWalkable(end));
        var queue = new ArrayDeque<TilePosition>();
        var visited = new HashSet<TilePosition>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            var at = queue.removeFirst();
            if (at.equals(end)) {
                return;
            }
            for (var offset : List.of(new TilePosition(0, 1), new TilePosition(0, -1),
                new TilePosition(1, 0), new TilePosition(-1, 0))) {
                int x = at.x() + offset.x();
                int y = at.y() + offset.y();
                if (x < 0 || y < 0 || x >= map.width() || y >= map.height()) {
                    continue;
                }
                var next = new TilePosition(x, y);
                if (map.collision().isWalkable(next) && visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        fail("Unreachable " + map.id() + ": " + start + " -> " + end);
    }
}
