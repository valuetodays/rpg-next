package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Replays the independent B1b layout delta on the bundled grid without shipping art. */
class VillageBankSeamTest {
    @TempDir Path directory;

    private StoryContentBundle candidate() throws IOException {
        return exportSeam(directory.resolve("pack"));
    }

    static StoryContentBundle exportSeam(Path root) throws IOException {
        StoryContentBundle.exportBundled(root);
        var original = StoryContentBundle.load(root);
        String patch;
        try (var input = Objects.requireNonNull(VillageBankSeamTest.class.getResourceAsStream("/b1b/seam.csv"))) {
            patch = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        int changes = 0;
        for (String id : java.util.List.of("M01", "M04")) {
            Path path = root.resolve(original.manifest().maps().get(id));
            boolean east = id.equals("M01");
            NeighborMapProjectionTest.property(path, east ? "visualEastNeighbor" : "visualWestNeighbor",
                east ? "M04,3" : "M01,-3");
            changes += applyTiles(path, id, patch);
        }
        assertEquals(98, changes);
        return StoryContentBundle.load(root);
    }

    static int applyTiles(Path path, String id, String patch) throws IOException {
        int changes = 0;
        var map = new JsonReader().parse(Files.readString(path));
        int width = map.getInt("width");
        for (String row : patch.lines().skip(1).toList()) {
            String[] fields = row.split(",");
            if (!id.equals(fields[0])) {
                continue;
            }
            var layer = map.get("layers").child;
            while (layer != null && !fields[1].equals(layer.getString("name"))) {
                layer = layer.next;
            }
            assertNotNull(layer, row);
            assertEquals("tilelayer", layer.getString("type"));
            int index = Integer.parseInt(fields[3]) * width + Integer.parseInt(fields[2]);
            var cell = layer.get("data").get(index);
            assertEquals(Integer.parseInt(fields[4]), cell.asInt(), row);
            cell.set(Long.parseLong(fields[5]), null);
            changes++;
        }
        Files.writeString(path, map.toJson(JsonWriter.OutputType.json));
        return changes;
    }

    @Test
    void originalGateDeniesThenOpensAndBothArrivalsSurviveSaveRestore() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(candidate());
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        assertEquals("M01", p.map());
        p.openInvestigation();
        p.flag("investigation_open");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        p.roundTrip(directory.resolve("bank.sav"));
        p.door("west_exit", "M01", "from_m04");
        p.roundTrip(directory.resolve("village.sav"));
    }

    @Test
    void seamPreservesEveryCollisionTileAndAllPortalAndSceneAnchors() throws IOException {
        var original = StoryContentBundle.load((Path) null);
        var next = candidate();
        assertEquals(original.portals(), next.portals());
        for (String id : original.maps().maps().keySet()) {
            var a = original.maps().map(id);
            var b = next.maps().map(id);
            assertEquals(a.triggers(), b.triggers());
            assertEquals(a.regions(), b.regions());
            assertEquals(a.spawns(), b.spawns());
            assertEquals(a.actors(), b.actors());
            for (int y = 0; y < a.height(); y++) {
                for (int x = 0; x < a.width(); x++) {
                    var tile = new TilePosition(x, y);
                    assertEquals(a.collision().isWalkable(tile), b.collision().isWalkable(tile));
                }
            }
        }
    }

    @Test
    void walkingApproachShowsActualPierTreeWaterAndVillageRoof() throws IOException {
        var maps = candidate().maps();
        var camera = new ExplorationCamera();
        var village = maps.map("M01").collision().grid();
        var bank = maps.map("M04").collision().grid();
        var east = maps.neighbors("M01");
        var west = maps.neighbors("M04");
        camera.update(village, GroundAnchor.atTile(village, 43, 17), "M01", 1, .016f, east);
        var right = east.visibleTiles(village, camera.x(), camera.y(), 690, 337);
        assertTrue(right.stream().anyMatch(t -> t.gid() == 4 && t.x() == village.worldWidth() + 7 * 32
            && t.y() == (27 - 16 + 3) * 32));
        assertTrue(right.stream().anyMatch(t -> t.gid() == 14 && t.x() == village.worldWidth()));
        assertTrue(right.stream().anyMatch(t -> t.gid() == 3 && t.x() == village.worldWidth()
            && t.y() == 19 * 32));
        assertFalse(right.stream().anyMatch(t -> t.gid() == 16));
        camera.update(bank, GroundAnchor.atTile(bank, 3, 14), "M04", 2, .016f, west);
        var left = west.visibleTiles(bank, camera.x(), camera.y(), 690, 337);
        assertTrue(left.stream().anyMatch(t -> t.gid() == 8 && t.x() == -8 * 32));
        assertTrue(left.stream().anyMatch(t -> t.gid() == 4 && t.x() == -2 * 32));
        assertTrue(left.stream().anyMatch(t -> t.gid() == 3 && t.x() == -32 && t.y() == 16 * 32));
    }

    @Test
    void continuousBridgeSpansBothMapsOnAllThreeRoadRows() throws IOException {
        var maps = candidate().maps();
        for (String id : java.util.List.of("M01", "M04")) {
            boolean village = id.equals("M01");
            var map = maps.map(id);
            var grid = map.collision().grid();
            var strip = maps.neighbors(id).visibleTiles(grid, village ? grid.worldWidth() : 0,
                village ? 592 : 496, 690, 337);
            for (int row = 17; row <= 19; row++) {
                int localRow = village ? row : row - 5;
                for (int x = village ? 45 : 0; x <= (village ? 47 : 1); x++) {
                    int index = localRow * map.width() + x;
                    for (var layer : map.tileLayers()) {
                        switch (layer.name()) {
                            case "Ground Decoration" -> assertEquals(4, layer.gidAt(index));
                            case "Entities", "Foreground" -> assertEquals(0, layer.gidAt(index));
                            default -> { }
                        }
                    }
                }
                int y = (map.height() - 1 - localRow) * 32;
                int edge = village ? grid.worldWidth() : -32;
                assertTrue(strip.stream().anyMatch(t -> t.x() == edge && t.y() == y && t.gid() == 4));
                assertFalse(strip.stream().anyMatch(t -> t.x() == edge && t.y() == y && t.gid() == 3));
            }
        }
    }
}
