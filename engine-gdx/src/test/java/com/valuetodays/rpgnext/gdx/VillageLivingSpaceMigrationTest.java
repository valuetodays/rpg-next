package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F10.07A4b: production appearance only; no loss of legal v18 save locations. */
class VillageLivingSpaceMigrationTest {
    private static final String V18 = "chapter-01-classified-v18";
    private static final String V19 = "chapter-01-classified-v19";
    @TempDir Path directory;

    private Path historicalV18() throws Exception {
        Path root = directory.resolve("historical-v18");
        HistoricalV19.export(root);
        var manifest = StoryContentBundle.load(root).manifest();
        assertEquals(V19, manifest.revision());
        for (String id : List.of("M01", "M04")) {
            Path target = root.resolve(manifest.maps().get(id));
            try (var input = java.util.Objects.requireNonNull(getClass().getResourceAsStream(
                "/fixtures/f10-07a2/" + target.getFileName()))) {
                if (id.equals("M04")) {
                    assertArrayEquals(input.readAllBytes(), Files.readAllBytes(target));
                } else {
                    Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        Path mf = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(mf, Files.readString(mf).replace("revision=" + V19, "revision=" + V18));
        assertEquals(V18, StoryContentBundle.load(root).manifest().revision());
        return root;
    }

    private static int gid(TiledBlockoutMap map, String layer, TilePosition t) {
        return map.tileLayers().stream().filter(l -> l.name().equals(layer)).findFirst().orElseThrow()
            .gidAt((map.height() - 1 - t.y()) * map.width() + t.x());
    }

    private static int facadeGid(int x, int y) {
        if (x == 7 && y >= 6 && y <= 9) {
            return new int[]{5, 11, 12, 5}[y - 6];
        }
        for (int[] r : List.of(new int[]{2, 8, 24}, new int[]{2, 7, 4},
            new int[]{41, 46, 24}, new int[]{35, 43, 4})) {
            if (y == r[2] && x >= r[0] && x <= r[1]) {
                return x == r[0] + 1 || x == r[1] - 1 ? 9 : 5;
            }
        }
        return 0;
    }

    @Test void formalV19ChangesOnlyThirtyTwoExistingBlockedExteriorTiles() throws Exception {
        Path home = directory.resolve("install");
        assertEquals(V19, HistoricalV19.installAndActivate(home, directory.resolve("frozen-v19-source")));
        Path current = ContentInstallation.resolve(home);
        Path old = historicalV18();
        var before = StoryContentBundle.load(old);
        var after = StoryContentBundle.load(current);
        assertEquals(V19, after.manifest().revision());
        assertEquals(before.manifest().files(), after.manifest().files());
        for (String file : before.manifest().files()) {
            if (!file.equals(StoryContentBundle.MANIFEST) && !file.equals(before.manifest().maps().get("M01"))) {
                assertArrayEquals(Files.readAllBytes(old.resolve(file)), Files.readAllBytes(current.resolve(file)), file);
            }
        }
        var base = before.maps().map("M01");
        var map = after.maps().map("M01");
        assertEquals(base.spatialData(), map.spatialData());
        assertEquals(base.objectLayers(), map.objectLayers());
        assertEquals(618, map.collision().blocked().size());
        assertEquals(1110, map.width() * map.height() - map.collision().blocked().size());
        int changed = 0;
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                var t = new TilePosition(x, y);
                for (var layer : base.tileLayers()) {
                    int oldGid = gid(base, layer.name(), t);
                    int expected = oldGid;
                    if (layer.name().equals("Entities") && facadeGid(x, y) != 0) {
                        assertFalse(map.collision().isWalkable(t));
                        assertEquals(8, oldGid);
                        expected = facadeGid(x, y);
                        changed++;
                    }
                    assertEquals(expected, gid(map, layer.name(), t), layer.name() + "/" + t);
                }
            }
        }
        assertEquals(32, changed);
        for (int y = 6; y <= 9; y++) {
            assertTrue(map.collision().isWalkable(new TilePosition(8, y)));
        }
        assertEquals(new TilePosition(23, 13), map.actors().get("zhou"));
    }

    @Test void allTwelveFormerCandidateFootprintRealV18SavesLoadV19AndRollback() throws Exception {
        Path home = directory.resolve("save-migration");
        assertEquals(V19, HistoricalV19.installAndActivate(home, directory.resolve("frozen-v19-source")));
        Path current = ContentInstallation.resolve(home);
        assertEquals(V18, ContentInstallation.install(home, historicalV18()));
        ContentInstallation.activate(home, V18);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        var checkpoints = new LinkedHashMap<Path, GameSave>();
        for (int y = 8; y <= 10; y++) {
            for (int x = 19; x <= 22; x++) {
                var target = new TilePosition(x, y);
                p.approachInteractionTiles(Set.of(target));
                var facing = p.game.runtime().facing("player");
                p.game.update(0, RuntimeCoordinator.Input.NONE);
                p.game.update(.01, new RuntimeCoordinator.Input(facing, null, false, false, List.of()));
                assertEquals(target, p.player());
                assertTrue(p.game.canSave());
                Path file = directory.resolve("v18-" + x + "-" + y + ".sav");
                GameSave save = p.game.snapshot();
                SaveFile.write(file, save);
                checkpoints.put(file, save);
            }
        }
        assertEquals(12, checkpoints.size());
        ContentInstallation.activate(home, V19);
        assertEquals(current, ContentInstallation.resolve(home));
        var migrated = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(current));
        for (var entry : checkpoints.entrySet()) {
            migrated.game.restore(SaveFile.read(entry.getKey()));
            migrated.speed();
            assertEquals(entry.getValue(), migrated.game.snapshot());
            assertTrue(migrated.game.canSave());
        }
        Path latest = directory.resolve("v19.sav");
        GameSave finalState = migrated.game.snapshot();
        SaveFile.write(latest, finalState);
        ContentInstallation.activate(home, V18);
        var rolledBack = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        rolledBack.game.restore(SaveFile.read(latest));
        assertEquals(finalState, rolledBack.game.snapshot());
        ContentInstallation.activate(home, V19);
        assertEquals(current, ContentInstallation.resolve(home));
        migrated.game.restore(SaveFile.read(latest));
        migrated.speed();
        assertEquals(finalState, migrated.game.snapshot());
        migrated.approachInteractionTiles(Set.of(new TilePosition(7, 7)));
        assertEquals(new TilePosition(8, 7), migrated.player());
        assertEquals(Direction.LEFT, migrated.game.runtime().facing("player"));
        migrated.game.update(0, RuntimeCoordinator.Input.NONE);
        migrated.game.update(.01, new RuntimeCoordinator.Input(Direction.LEFT, null, false, false, List.of()));
        assertEquals(new TilePosition(8, 7), migrated.player());
        migrated.game.update(0, RuntimeCoordinator.Input.NONE);
        migrated.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertNull(migrated.game.runtime().activeEvent());
        assertEquals("M01", migrated.map());
        migrated.roundTrip(directory.resolve("formal-workshop.sav"));
        migrated.repeatDialogue("zhou", "npc_zhou_default", "修东西");
    }
}
