package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F10.07A2/A3: preserve the isolated candidate and old geometry, verify the promoted real pack. */
class NaturalBoundaryCandidateTest {
    private static final String FIXTURE = "/fixtures/f10-07a2/";
    private static final String V17_FIXTURE = "/fixtures/f10-07a3/v17/";
    private static final String V17 = "chapter-01-classified-v17";
    private static final String V18 = "chapter-01-classified-v18";
    private static final String V19 = "chapter-01-classified-v19";
    private static final int WATER = 3;
    private static final int ROAD = 2;
    private static final int TRUNK = 13;
    private static final int CANOPY = 14;
    private static final int SHORE = 15;
    @TempDir Path directory;

    private static InputStream fixture(String name) {
        return java.util.Objects.requireNonNull(NaturalBoundaryCandidateTest.class.getResourceAsStream(FIXTURE + name), name);
    }

    private Path exportVariant(String name, String prefix, String revision) throws Exception {
        Path root = directory.resolve(name);
        StoryContentBundle.exportBundled(root);
        var manifest = StoryContentBundle.load(root).manifest();
        assertEquals(V19, manifest.revision());
        for (String id : List.of("M01", "M04")) {
            Path target = root.resolve(manifest.maps().get(id));
            try (var input = java.util.Objects.requireNonNull(getClass().getResourceAsStream(
                prefix + target.getFileName()), target.toString())) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Path manifestFile = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifestFile, Files.readString(manifestFile)
            .replace("revision=" + V19, "revision=" + revision));
        for (String file : manifest.files()) {
            if (file.equals(StoryContentBundle.MANIFEST) || file.equals(manifest.maps().get("M01"))
                || file.equals(manifest.maps().get("M04"))) {
                continue;
            }
            try (var original = StoryContentBundle.bundled(getClass().getClassLoader()).open(file)) {
                assertArrayEquals(original.readAllBytes(), Files.readAllBytes(root.resolve(file)), file);
            }
        }
        var loaded = StoryContentBundle.load(root);
        assertEquals(revision, loaded.manifest().revision());
        assertEquals(manifest.files(), loaded.manifest().files());
        return root;
    }

    private Path legacyRoot() throws Exception {
        return exportVariant("legacy-v17", V17_FIXTURE, V17);
    }

    private Path activateHistoricalV18(Path home) throws Exception {
        assertEquals(V19, ContentInstallation.initialize(home));
        var source = exportVariant("historical-v18", FIXTURE, V18);
        assertEquals(V18, ContentInstallation.install(home, source));
        ContentInstallation.activate(home, V18);
        return ContentInstallation.resolve(home);
    }

    private StoryContentBundle candidate() throws Exception {
        return StoryContentBundle.load(exportVariant("candidate", FIXTURE, "fixture-f10-07a2"));
    }

    private static int gid(TiledBlockoutMap map, String layer, TilePosition tile) {
        assertTrue(map.collision().grid().contains(tile.x(), tile.y()));
        return map.tileLayers().stream().filter(l -> l.name().equals(layer)).findFirst().orElseThrow()
            .gidAt((map.height() - 1 - tile.y()) * map.width() + tile.x());
    }

    private static boolean edge(TiledBlockoutMap map, TilePosition tile) {
        return tile.x() == 0 || tile.y() == 0 || tile.x() == map.width() - 1 || tile.y() == map.height() - 1;
    }

    private static int bareBoundary(TiledBlockoutMap map) {
        return (int) map.collision().blocked().stream().filter(t -> edge(map, t))
            .filter(t -> gid(map, "Ground Decoration", t) == 0 && gid(map, "Entities", t) == 0
                && gid(map, "Foreground", t) == 0).count();
    }

    private static Set<TilePosition> reachable(TiledBlockoutMap map) {
        var visited = new HashSet<TilePosition>();
        var pending = new ArrayDeque<TilePosition>();
        var start = map.spawns().get("player");
        pending.add(start);
        visited.add(start);
        while (!pending.isEmpty()) {
            var tile = pending.removeFirst();
            for (var next : List.of(new TilePosition(tile.x() - 1, tile.y()), new TilePosition(tile.x() + 1, tile.y()),
                new TilePosition(tile.x(), tile.y() - 1), new TilePosition(tile.x(), tile.y() + 1))) {
                if (map.collision().isWalkable(next) && visited.add(next)) {
                    pending.addLast(next);
                }
            }
        }
        return Set.copyOf(visited);
    }

    @Test void formalSevenMapAuditReproducesA1CountsWithoutTreatingStaffSpaceAsDefect() throws Exception {
        // Reproduce A1 against the immutable pre-migration map snapshot.
        var formal = StoryContentBundle.load(legacyRoot());
        assertEquals(V17, formal.manifest().revision());
        // width, height, blocked, walkable, reachable, blocked boundary, bare blocked boundary.
        Map<String, List<Integer>> expected = Map.of(
            "M01", List.of(48, 36, 618, 1110, 1110, 164, 150),
            "M02", List.of(22, 16, 109, 243, 243, 72, 1),
            "M03", List.of(18, 14, 91, 161, 140, 60, 0),
            "M04", List.of(44, 28, 322, 910, 910, 140, 105),
            "M05", List.of(22, 16, 117, 235, 235, 72, 0),
            "M07", List.of(12, 10, 54, 66, 66, 40, 1),
            "M08", List.of(8, 7, 31, 25, 25, 26, 0));
        assertEquals(expected.keySet(), formal.maps().maps().keySet());
        for (var entry : formal.maps().maps().entrySet()) {
            var map = entry.getValue();
            int blocked = map.collision().blocked().size();
            assertEquals(expected.get(entry.getKey()), List.of(map.width(), map.height(), blocked,
                map.width() * map.height() - blocked, reachable(map).size(),
                (int) map.collision().blocked().stream().filter(t -> edge(map, t)).count(), bareBoundary(map)),
                entry.getKey());
        }
        assertEquals(1, formal.maps().map("M02").collision().blocked().stream()
            .filter(t -> t.equals(new TilePosition(19, 15))).count());
        assertEquals(1, formal.maps().map("M07").collision().blocked().stream()
            .filter(t -> t.equals(new TilePosition(9, 0))).count());
        assertTrue(reachable(formal.maps().map("M03")).contains(new TilePosition(14, 8)));
        assertFalse(reachable(formal.maps().map("M03")).contains(new TilePosition(14, 10)));
    }

    @Test void isolatedOutdoorBoundariesHaveWaterOrTreeCoverageAndPreserveEverySpatialCell() throws Exception {
        var normal = StoryContentBundle.load(legacyRoot());
        var candidate = candidate();
        for (String id : normal.maps().maps().keySet()) {
            var original = normal.maps().map(id);
            var map = candidate.maps().map(id);
            assertEquals(original.width(), map.width());
            assertEquals(original.height(), map.height());
            assertEquals(original.objectLayers(), map.objectLayers(), id);
            assertEquals(original.collision().blocked(), map.collision().blocked(), id);
            assertEquals(original.spawns(), map.spawns(), id);
            assertEquals(original.actors(), map.actors(), id);
            assertEquals(reachable(original), reachable(map), id);
            for (int y = 0; y < map.height(); y++) {
                for (int x = 0; x < map.width(); x++) {
                    var tile = new TilePosition(x, y);
                    boolean outdoor = id.equals("M01") || id.equals("M04");
                    if (outdoor && edge(map, tile)) {
                        assertFalse(map.collision().isWalkable(tile), id + "/" + tile);
                        assertTrue(gid(map, "Ground Decoration", tile) == WATER
                            || gid(map, "Entities", tile) == TRUNK, id + "/" + tile);
                    }
                    for (var layer : map.tileLayers()) {
                        boolean shoreline = id.equals("M01") && layer.name().equals("Ground Decoration")
                            && x == 46 && y >= 3 && y <= 10;
                        boolean overhang = layer.name().equals("Foreground") &&
                            (id.equals("M01") && tile.equals(new TilePosition(46, 23))
                                || id.equals("M04") && tile.equals(new TilePosition(1, 20)));
                        if (!outdoor || (!edge(map, tile) && !shoreline && !overhang) || layer.name().equals("Ground")) {
                            assertEquals(gid(original, layer.name(), tile), gid(map, layer.name(), tile),
                                id + "/" + layer.name() + "/" + tile);
                        }
                    }
                }
            }
            if (id.equals("M01") || id.equals("M04")) {
                assertEquals(0, bareBoundary(map));
            }
        }
        // The immutable v17 maps retain the exact old audit counts; v18 has no bare edge.
        assertEquals(150, bareBoundary(normal.maps().map("M01")));
        assertEquals(105, bareBoundary(normal.maps().map("M04")));
        var formal = StoryContentBundle.load((Path) null);
        assertEquals(0, bareBoundary(formal.maps().map("M01")));
        assertEquals(0, bareBoundary(formal.maps().map("M04")));
    }

    private static int[] numbers(Properties properties, String key, int length) {
        String value = properties.getProperty(key);
        assertNotNull(value, key);
        int[] parsed = java.util.Arrays.stream(value.split(",")).mapToInt(Integer::parseInt).toArray();
        assertEquals(length, parsed.length, key);
        return parsed;
    }

    @Test void offsetSeamMatchesTerrainAndOneAuthoredGroveHasTwoNonOverlappingClips() throws Exception {
        assertSeam(candidate());
    }

    private static void assertSeam(StoryContentBundle candidate) throws Exception {
        var west = candidate.maps().map("M01");
        var east = candidate.maps().map("M04");
        var props = new Properties();
        try (var input = fixture("seam.properties")) {
            props.load(input);
        }
        assertEquals("east-bank-border-grove", props.getProperty("seam.woodland.id"));
        int[] w = numbers(props, "M01.origin", 2);
        int[] e = numbers(props, "M04.origin", 2);
        assertArrayEquals(new int[] {0, 0}, w);
        assertArrayEquals(new int[] {48, 3}, e);
        assertEquals(w[0] + west.width(), e[0]);
        assertEquals(28, east.height());
        for (int row = 0; row < east.height(); row++) {
            int worldY = e[1] + row;
            var a = new TilePosition(west.width() - 1, worldY - w[1]);
            var b = new TilePosition(0, row);
            int terrain = worldY <= 10 ? WATER : worldY <= 13 ? SHORE :
                worldY >= 16 && worldY <= 18 ? ROAD : 0;
            assertEquals(terrain, gid(west, "Ground Decoration", a), "west row " + worldY);
            assertEquals(terrain, gid(east, "Ground Decoration", b), "east row " + worldY);
            assertEquals(gid(west, "Entities", a), gid(east, "Entities", b));
            assertEquals(gid(west, "Foreground", a), gid(east, "Foreground", b));
        }
        int[] origin = numbers(props, "seam.woodland.origin", 2);
        int[] size = numbers(props, "seam.woodland.size", 2);
        int baseGid = Integer.parseInt(props.getProperty("seam.woodland.baseGid"));
        int canopyGid = Integer.parseInt(props.getProperty("seam.woodland.canopyGid"));
        assertEquals(TRUNK, baseGid);
        assertEquals(CANOPY, canopyGid);
        var expected = new HashSet<TilePosition>();
        for (int y = origin[1]; y < origin[1] + size[1]; y++) {
            for (int x = origin[0]; x < origin[0] + size[0]; x++) {
                expected.add(new TilePosition(x, y));
            }
        }
        var covered = new HashSet<TilePosition>();
        for (String id : List.of("M01", "M04")) {
            var map = candidate.maps().map(id);
            int[] offset = numbers(props, id + ".origin", 2);
            int[] clip = numbers(props, "seam.woodland." + id, 4);
            assertEquals(1, clip[2]);
            assertEquals(3, clip[3]);
            for (int y = clip[1]; y < clip[1] + clip[3]; y++) {
                for (int x = clip[0]; x < clip[0] + clip[2]; x++) {
                    var tile = new TilePosition(x, y);
                    var world = new TilePosition(x + offset[0], y + offset[1]);
                    assertTrue(covered.add(world), "Duplicate clipped world tile " + world);
                    assertEquals(baseGid, gid(map, "Entities", tile));
                    assertEquals(world.y() == origin[1] ? 0 : canopyGid, gid(map, "Foreground", tile));
                }
            }
        }
        assertEquals(expected, covered);
        // Adjacent overhang is drawn above a legal walkable cell, never adds collision.
        for (var sample : Map.of("M01", new TilePosition(46, 23), "M04", new TilePosition(1, 20)).entrySet()) {
            var map = candidate.maps().map(sample.getKey());
            assertEquals(CANOPY, gid(map, "Foreground", sample.getValue()));
            assertTrue(map.collision().isWalkable(sample.getValue()));
        }
    }

    @Test void realGuardedTransferMovementAndDiskSaveStillUseOriginalPortals() throws Exception {
        verifyGuardedRoute(new ChapterOnePlaythroughTest.Playthrough(candidate()));
    }

    private void verifyGuardedRoute(ChapterOnePlaythroughTest.Playthrough p) throws Exception {
        assertFalse(p.game.runtime().progress().flag("investigation_open"));
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        assertEquals("先回村里吧，别急着往东走。", p.game.runtime().dialogue().text());
        p.drain();
        assertEquals("M01", p.map());
        assertEquals(new TilePosition(44, 17), p.player());
        move(p, Direction.RIGHT, new TilePosition(45, 17));
        move(p, Direction.RIGHT, new TilePosition(46, 17));
        block(p, Direction.RIGHT, new TilePosition(46, 17));
        assertFalse(p.game.runtime().progress().flag("investigation_open"));
        p.roundTrip(directory.resolve("guarded-village.sav"));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        assertEquals(new TilePosition(3, 14), p.player());
        assertEquals(Direction.RIGHT, p.game.runtime().facing("player"));
        p.roundTrip(directory.resolve("east-bank.sav"));
        for (int y = 13; y >= 8; y--) {
            move(p, Direction.DOWN, new TilePosition(3, y));
        }
        block(p, Direction.DOWN, new TilePosition(3, 8));
        assertEquals("M04", p.map());
        p.door("west_exit", "M01", "from_m04");
        assertEquals(new TilePosition(43, 17), p.player());
        assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
        p.roundTrip(directory.resolve("return-village.sav"));
        assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
        p.flag("investigation_open");
    }

    @Test void installedFormalV18UsesExactApprovedCandidateAndKeepsV17Geometry() throws Exception {
        Path home = directory.resolve("formal-v18");
        Path installed = activateHistoricalV18(home);
        var formal = StoryContentBundle.load(installed);
        var legacy = StoryContentBundle.load(legacyRoot());
        assertEquals(V18, formal.manifest().revision());
        assertEquals(legacy.manifest().files(), formal.manifest().files());
        for (String id : List.of("M01", "M04")) {
            String path = formal.manifest().maps().get(id);
            try (var approved = fixture(Path.of(path).getFileName().toString())) {
                assertArrayEquals(approved.readAllBytes(), Files.readAllBytes(installed.resolve(path)), id);
            }
            var before = legacy.maps().map(id);
            var after = formal.maps().map(id);
            assertEquals(before.spatialData(), after.spatialData(), id);
            assertEquals(before.objectLayers(), after.objectLayers(), id);
            assertEquals(reachable(before), reachable(after), id);
            assertEquals(0, bareBoundary(after), id);
        }
        assertSeam(formal);
    }

    @Test void actualInstalledV18UsesGuardedRouteAndCanRollBackAndReactivateV17Save() throws Exception {
        Path home = directory.resolve("migration-home");
        Path newInstallation = activateHistoricalV18(home);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(newInstallation));
        verifyGuardedRoute(p);
        var before = p.game.snapshot();
        Path save = directory.resolve("boundary-migration.sav");
        SaveFile.write(save, before);

        Path oldSource = legacyRoot();
        assertEquals(V17, ContentInstallation.install(home, oldSource));
        assertEquals(newInstallation, ContentInstallation.resolve(home));
        ContentInstallation.activate(home, V17);
        var old = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        old.game.restore(SaveFile.read(save));
        old.speed();
        assertEquals(before, old.game.snapshot());
        old.door("east_exit", "M04", "player");
        assertEquals(Direction.RIGHT, old.game.runtime().facing("player"));
        var oldState = old.game.snapshot();
        SaveFile.write(save, oldState);
        ContentInstallation.activate(home, V18);
        assertEquals(newInstallation, ContentInstallation.resolve(home));
        var current = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(newInstallation));
        current.game.restore(SaveFile.read(save));
        current.speed();
        assertEquals(oldState, current.game.snapshot());
        current.door("west_exit", "M01", "from_m04");
        assertEquals(new TilePosition(43, 17), current.player());
        assertEquals(Direction.LEFT, current.game.runtime().facing("player"));
        current.flag("investigation_open");
        current.roundTrip(directory.resolve("reactivated-v18.sav"));
        for (String id : List.of("M01", "M04")) {
            String path = StoryContentBundle.load(newInstallation).manifest().maps().get(id);
            try (var approved = fixture(Path.of(path).getFileName().toString())) {
                assertArrayEquals(approved.readAllBytes(), Files.readAllBytes(newInstallation.resolve(path)), id);
            }
        }
    }

    private static void move(ChapterOnePlaythroughTest.Playthrough p, Direction direction, TilePosition expected) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(.01, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
        assertEquals(expected, p.player());
        assertTrue(p.game.canSave());
    }

    private static void block(ChapterOnePlaythroughTest.Playthrough p, Direction direction, TilePosition expected) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(.01, new RuntimeCoordinator.Input(direction, direction, false, false, List.of()));
        for (int i = 0; i < 30; i++) {
            p.game.update(.01, new RuntimeCoordinator.Input(null, direction, false, false, List.of()));
            assertEquals(expected, p.player());
        }
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals(direction, p.game.runtime().facing("player"));
        assertTrue(p.game.canSave());
    }
}
