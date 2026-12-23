package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

    private StoryContentBundle prototype() throws Exception {
        Path root = directory.resolve("inn-prototype");
        StoryContentBundle.exportBundled(root);
        var baseline = StoryContentBundle.load(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Path chapter = root.resolve(baseline.manifest().chapter());
        Path art = root.resolve(baseline.manifest().art());
        Path hall = root.resolve(baseline.manifest().maps().get("M02"));
        Path kitchen = hall.resolveSibling("m07-inn-kitchen.tmj");
        try (var input = fixture("inn.tmj")) {
            Files.copy(input, hall, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        try (var input = fixture("kitchen.tmj")) {
            Files.copy(input, kitchen);
        }
        Files.writeString(manifest, Files.readString(manifest)
            .replace("maps=M01,M02,M03,M04,M05", "maps=M01,M02,M03,M04,M05,M07")
            + "\nmap.M07=maps/chapter-01/m07-inn-kitchen.tmj\n");
        try (var input = fixture("events.properties")) {
            Files.writeString(chapter, Files.readString(chapter)
                .replace("maps=M01,M02,M03,M04,M05", "maps=M01,M02,M03,M04,M05,M07")
                .replace("map.M02.events=exit_inn,", "map.M02.events=exit_inn,enter_kitchen,")
                + new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        Files.writeString(art, Files.readString(art) + "\nmap.M07=COURTYARD\n");
        return StoryContentBundle.load(root);
    }

    @Test void serviceAccessPreservesTheHallAndKitchenWorkingSpace() throws Exception {
        var baseline = StoryContentBundle.load((Path) null);
        var bundle = prototype();
        var original = baseline.maps().map("M02");
        var hall = bundle.maps().map("M02");
        var kitchen = bundle.maps().map("M07");
        assertEquals(original.actors(), hall.actors());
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
        assertFalse(baseline.manifest().maps().containsKey("M07"));
    }

    @Test void playerCanEnterSaveRestoreAndReturnWithoutPortalBounce() throws Exception {
        var bundle = prototype();
        var game = GameSession.forChapter(bundle.base(), bundle.chapter());
        game.newGame();
        game.runtime().resetMap("M02", new TilePosition(20, 14));
        step(game, Direction.LEFT);
        assertEquals("M07", game.runtime().map().id());
        assertEquals(new TilePosition(9, 2), game.runtime().movement().position("player"));
        var saved = game.snapshot();
        Path savePath = directory.resolve("kitchen.sav");
        SaveFile.write(savePath, saved);
        var reloaded = GameSession.forChapter(bundle.base(), bundle.chapter());
        reloaded.restore(SaveFile.read(savePath));
        assertEquals(saved, reloaded.snapshot());
        step(reloaded, Direction.DOWN);
        assertEquals("M02", reloaded.runtime().map().id());
        assertEquals(new TilePosition(20, 14), reloaded.runtime().movement().position("player"));
        assertEquals(saved.world().flags(), reloaded.snapshot().world().flags());
    }

    private static void step(GameSession game, Direction direction) {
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
