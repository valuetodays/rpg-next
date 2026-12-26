package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class NeighborMapProjectionTest {
    @TempDir Path directory;

    private Path export(String name) throws IOException {
        Path root = directory.resolve(name);
        StoryContentBundle.exportBundled(root);
        return root;
    }

    static void property(Path file, String key, String value) throws IOException {
        JsonValue map = new JsonReader().parse(Files.readString(file));
        JsonValue prop = new JsonValue(JsonValue.ValueType.object);
        prop.addChild("name", new JsonValue(key));
        prop.addChild("type", new JsonValue("string"));
        prop.addChild("value", new JsonValue(value));
        map.get("properties").addChild(prop);
        Files.writeString(file, map.toJson(JsonWriter.OutputType.json));
    }

    private static Path map(Path root, String name) {
        return root.resolve("maps/chapter-01/" + name + ".tmj");
    }

    private StoryContentBundle linked(String name) throws IOException {
        Path root = export(name);
        property(map(root, "m01-qingxi-village"), "visualEastNeighbor", "M04,3");
        property(map(root, "m04-east-bank"), "visualWestNeighbor", "M01,-3");
        return StoryContentBundle.load(root);
    }

    @Test
    void unconfiguredBundledMapsRetainOriginalCameraAndHaveNoNeighborTiles() throws IOException {
        var maps = StoryContentBundle.load((Path) null).maps();
        var map = maps.map("M01");
        var grid = map.collision().grid();
        var camera = new ExplorationCamera();
        var previous = new ExplorationCamera();
        for (var tile : java.util.List.of(new TilePosition(24, 18), new TilePosition(44, 17),
            new TilePosition(47, 35), new TilePosition(0, 0))) {
            var player = GroundAnchor.atTile(grid, tile.x(), tile.y());
            camera.update(grid, player, map.id(), 1, .05f, maps.neighbors(map.id()));
            previous.update(grid, player, map.id(), 1, .05f);
            assertEquals(previous.x(), camera.x());
            assertEquals(previous.y(), camera.y());
            assertFalse(maps.neighbors(map.id()).active());
            assertTrue(maps.neighbors(map.id()).visibleTiles(grid, camera.x(), camera.y(), 690, 337).isEmpty());
        }
    }

    @Test
    void reciprocalSourceOnlySeamDoesNotChangeAnyLogicalSpatialDataOrPortal() throws IOException {
        var original = StoryContentBundle.load((Path) null);
        var linked = linked("spatial");
        assertEquals(original.portals(), linked.portals());
        for (String id : original.maps().maps().keySet()) {
            var before = original.maps().map(id);
            var after = linked.maps().map(id);
            var grid = before.collision().grid();
            assertEquals(grid, after.collision().grid());
            assertEquals(before.triggers(), after.triggers());
            assertEquals(before.regions(), after.regions());
            assertEquals(before.spawns(), after.spawns());
            assertEquals(before.actors(), after.actors());
            for (int y = 0; y < grid.rows(); y++) {
                for (int x = 0; x < grid.columns(); x++) {
                    var position = new TilePosition(x, y);
                    assertEquals(before.collision().isWalkable(position), after.collision().isWalkable(position));
                }
            }
            assertEquals(id.equals("M01") || id.equals("M04"), linked.maps().neighbors(id).active());
        }
    }

    @Test
    void rejectsUnknownSelfMissingReciprocalWrongOffsetAndNonOverlappingLinks() throws IOException {
        for (String[] values : new String[][] {
            {"M99,3", ""},
            {"M01,3", ""},
            {"M04,3", ""},
            {"M04,3", "M01,-4"},
            {"M04,100", "M01,-100"},
            {"M04,not-a-number", "M01,-3"}
        }) {
            Path root = export("invalid-" + java.util.Arrays.hashCode(values));
            property(map(root, "m01-qingxi-village"), "visualEastNeighbor", values[0]);
            if (!values[1].isEmpty()) {
                property(map(root, "m04-east-bank"), "visualWestNeighbor", values[1]);
            }
            assertThrows(IOException.class, () -> StoryContentBundle.load(root), java.util.Arrays.toString(values));
        }
    }

    @Test
    void cameraAtBothOriginalPortalsExposesAtMostHalfViewportAndSnapsOnTransfer() throws IOException {
        var maps = linked("portal").maps();
        var village = maps.map("M01").collision().grid();
        var bank = maps.map("M04").collision().grid();
        var camera = new ExplorationCamera();
        var east = maps.neighbors("M01");
        camera.update(village, GroundAnchor.atTile(village, 44, 17), "M01", 1, .016f, east);
        assertEquals(GroundAnchor.atTile(village, 44, 17).x(), camera.x(), .001f);
        assertEquals(233f, camera.x() + 345f - village.worldWidth(), .001f);
        assertEquals(village.worldWidth(), east.limits(village, 690)
            .clamp(village.worldWidth() + 20), .001f);
        var west = maps.neighbors("M04");
        camera.update(bank, GroundAnchor.atTile(bank, 3, 14), "M04", 2, .016f, west);
        assertEquals(GroundAnchor.atTile(bank, 3, 14).x(), camera.x(), .001f);
        assertEquals(0f, west.limits(bank, 690).clamp(-20), .001f);
        assertEquals(233f, 345f - camera.x(), .001f);
    }

    @Test
    void sameTileUsesSameAtlasAndWorldOffsetInBothDirectionsWithoutDrawingInsideActiveMap() throws IOException {
        var maps = linked("tiles").maps();
        var village = maps.map("M01").collision().grid();
        var bank = maps.map("M04").collision().grid();
        var e = maps.neighbors("M01");
        var w = maps.neighbors("M04");
        var eastTiles = e.visibleTiles(village, village.worldWidth(), 600, 690, 337);
        var westTiles = w.visibleTiles(bank, 0, 504, 690, 337);
        assertFalse(eastTiles.isEmpty());
        assertFalse(westTiles.isEmpty());
        assertTrue(eastTiles.stream().allMatch(tile -> tile.map().id().equals("M04")
            && tile.x() >= village.worldWidth()
            && tile.x() < village.worldWidth() + 345
            && tile.x() % 32 == 0 && tile.y() % 32 == 0));
        assertTrue(westTiles.stream().allMatch(tile -> tile.map().id().equals("M01")
            && tile.x() + 32 <= 0 && tile.x() + 32 > -345));
        // M04 row 17 becomes M01 row 22 at the exact same global elevation.
        assertTrue(eastTiles.stream().anyMatch(tile -> tile.x() == village.worldWidth() + 10 * 32
            && tile.y() == (bank.rows() - 1 - 17 + 3) * 32));
        assertTrue(westTiles.stream().anyMatch(tile -> tile.x() == -32
            && tile.y() == (village.rows() - 1 - 22 - 3) * 32));
        assertTrue(e.visibleTiles(village, village.worldWidth() + 1, 600, 690, 337).isEmpty());
        assertTrue(w.visibleTiles(bank, -1, 504, 690, 337).isEmpty());
    }

    @Test
    void partialCoverageKeepsHorizontalBoundsAndViewportSizesRemainBounded() throws IOException {
        var maps = linked("coverage").maps();
        var grid = maps.map("M01").collision().grid();
        var projection = maps.neighbors("M01");
        assertEquals(grid.worldWidth(), projection.limits(grid, 690).max(), .001f);
        assertFalse(projection.visibleTiles(grid, grid.worldWidth(), 168.5f, 690, 337).isEmpty());
        assertTrue(projection.visibleTiles(grid, grid.worldWidth(), -200, 690, 337).isEmpty());
        for (float width : new float[] {321, 690, 901}) {
            var limits = projection.limits(grid, width);
            assertEquals(grid.worldWidth(), limits.max(), .001f);
            assertEquals(width / 2, limits.max() + width / 2 - grid.worldWidth(), .001f);
            assertTrue(projection.visibleTiles(grid, limits.max(), 600, width, 337)
                .stream().allMatch(tile -> tile.x() < grid.worldWidth() + width / 2));
        }
    }
}
