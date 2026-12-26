package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class VillageWestPathTest {
    @TempDir Path directory;

    static StoryContentBundle candidate(Path root) throws IOException {
        var before = InteriorDoorCandidateTest.candidate(root);
        Path path = root.resolve(before.manifest().maps().get("M01"));
        try (var input = Objects.requireNonNull(VillageWestPathTest.class.getResourceAsStream("/b3-west/west.csv"))) {
            String patch = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(143, VillageBankSeamTest.applyTiles(path, "M01", patch));
        }
        var after = StoryContentBundle.load(root);
        assertEquals(before.portals(), after.portals());
        return after;
    }

    @Test
    void streamMatchesBlockedEdgeAndBothPathsRemainOpen() throws Exception {
        var village = candidate(directory.resolve("pack")).maps().map("M01");
        var before = StoryContentBundle.load((Path) null).maps().map("M01");
        assertEquals(before.regions(), village.regions());
        assertEquals(before.triggers(), village.triggers());
        assertEquals(before.spawns(), village.spawns());
        assertEquals(before.actors(), village.actors());
        var ground = village.tileLayers().stream()
            .filter(layer -> layer.name().equals("Ground Decoration")).findFirst().orElseThrow();
        for (int row = 0; row < village.height(); row++) {
            int y = village.height() - 1 - row;
            for (int x = 0; x < village.width(); x++) {
                var tile = new TilePosition(x, y);
                boolean open = village.collision().isWalkable(tile);
                assertEquals(before.collision().isWalkable(tile), open);
                int gid = ground.gidAt(row * village.width() + x);
                if (x == 0) {
                    assertEquals(3, gid);
                    assertFalse(open);
                }
                if (x == 1 && row >= 3 && row <= 33) {
                    assertEquals(15, gid);
                    assertTrue(open);
                }
            }
        }
    }

    @Test
    void followBothBranchesAndRestoreAtRiverWithoutTransfer() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(candidate(directory.resolve("pack")));
        walk(p, Direction.LEFT, 8, 1, 17);
        walk(p, Direction.LEFT, 1, 1, 17);
        p.roundTrip(directory.resolve("river.sav"));
        assertEquals(new TilePosition(1, 17), p.player());
        walk(p, Direction.UP, 15, 1, 32);
        walk(p, Direction.RIGHT, 8, 9, 32);
        walk(p, Direction.DOWN, 15, 9, 17);
        walk(p, Direction.LEFT, 8, 1, 17);
        walk(p, Direction.DOWN, 15, 1, 2);
        walk(p, Direction.RIGHT, 8, 9, 2);
        walk(p, Direction.UP, 7, 9, 9);
        p.enterElderHome();
        p.leaveElderHome();
    }

    private static void walk(ChapterOnePlaythroughTest.Playthrough p, Direction direction, int count, int x, int y) {
        for (int i = 0; i < count; i++) {
            p.game.update(0, RuntimeCoordinator.Input.NONE);
            p.game.update(.01, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
            assertEquals("M01", p.map());
            assertTrue(p.game.canSave());
        }
        assertEquals(new TilePosition(x, y), p.player());
    }
}
