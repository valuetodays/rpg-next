package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F10.07A4: isolated geometry and actual gameplay, not a production map migration. */
class VillageLivingSpaceCandidateTest {
    private static final String V19 = "chapter-01-classified-v19";
    private static final String FIXTURE = "fixture-f10-07a4";
    @TempDir Path directory;

    private StoryContentBundle candidate() throws Exception {
        Path root = directory.resolve("candidate");
        var bundledBefore = StoryContentBundle.load((Path) null).manifest();
        HistoricalV19.export(root);
        var manifest = StoryContentBundle.load(root).manifest();
        assertEquals(V19, manifest.revision());
        String mapFile = manifest.maps().get("M01");
        try (var input = java.util.Objects.requireNonNull(getClass().getResourceAsStream(
            "/fixtures/f10-07a4/m01-qingxi-village.tmj"))) {
            Files.copy(input, root.resolve(mapFile), StandardCopyOption.REPLACE_EXISTING);
        }
        Path manifestFile = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifestFile, Files.readString(manifestFile)
            .replace("revision=" + V19, "revision=" + FIXTURE));
        for (String file : manifest.files()) {
            if (file.equals(StoryContentBundle.MANIFEST) || file.equals(mapFile)) {
                continue;
            }
            try (var original = HistoricalV19.source().open(file)) {
                assertArrayEquals(original.readAllBytes(), Files.readAllBytes(root.resolve(file)), file);
            }
        }
        var result = StoryContentBundle.load(root);
        assertEquals(FIXTURE, result.manifest().revision());
        assertEquals(manifest.files(), result.manifest().files());
        assertEquals(bundledBefore, StoryContentBundle.load((Path) null).manifest());
        return result;
    }

    private static Set<TilePosition> footprint() {
        var result = new HashSet<TilePosition>();
        for (int y = 8; y <= 10; y++) {
            for (int x = 19; x <= 22; x++) {
                result.add(new TilePosition(x, y));
            }
        }
        return Set.copyOf(result);
    }

    private static Set<TilePosition> reachable(TiledBlockoutMap map) {
        var result = new HashSet<TilePosition>();
        var queue = new ArrayDeque<TilePosition>();
        var start = map.spawns().get("player");
        result.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            var t = queue.removeFirst();
            for (var next : List.of(new TilePosition(t.x() - 1, t.y()), new TilePosition(t.x() + 1, t.y()),
                new TilePosition(t.x(), t.y() - 1), new TilePosition(t.x(), t.y() + 1))) {
                if (map.collision().isWalkable(next) && result.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return result;
    }

    private static int gid(TiledBlockoutMap map, String layer, TilePosition t) {
        return map.tileLayers().stream().filter(l -> l.name().equals(layer)).findFirst().orElseThrow()
            .gidAt((map.height() - 1 - t.y()) * map.width() + t.x());
    }

    // Four existing residential facades: no invented ownership, just a different exterior.
    private static int facadeGid(int x, int y) {
        for (int[] r : List.of(new int[]{2, 8, 24}, new int[]{2, 7, 4},
            new int[]{41, 46, 24}, new int[]{35, 43, 4})) {
            if (y == r[2] && x >= r[0] && x <= r[1]) {
                return x == r[0] + 1 || x == r[1] - 1 ? 9 : 5;
            }
        }
        return 0;
    }

    @Test void isolatedHomeAndFacadesChangeOnlyDeclaredTilesAndNoExistingRouteIsDisconnected() throws Exception {
        // A4 was authored against v18, whose map is the immutable approved A2 fixture.
        TiledBlockoutMap formal;
        try (var original = java.util.Objects.requireNonNull(getClass().getResourceAsStream(
            "/fixtures/f10-07a2/m01-qingxi-village.tmj"))) {
            formal = TiledBlockoutMap.load(original);
        }
        var map = candidate().maps().map("M01");
        assertEquals(48, map.width());
        assertEquals(36, map.height());
        assertEquals(formal.spawns(), map.spawns());
        assertEquals(formal.actors(), map.actors());
        assertEquals(new TilePosition(23, 13), map.actors().get("zhou"));
        for (String layer : formal.objectLayers().keySet()) {
            if (!layer.equals("Collision")) {
                assertEquals(formal.objectLayers().get(layer), map.objectLayers().get(layer), layer);
            }
        }
        var oldCollision = formal.objectLayers().get("Collision");
        var newCollision = map.objectLayers().get("Collision");
        assertEquals(oldCollision, newCollision.subList(0, oldCollision.size()));
        assertEquals(oldCollision.size() + 1, newCollision.size());
        assertEquals("zhou-home-workshop", newCollision.getLast().name());
        assertEquals(618, formal.collision().blocked().size());
        var expected = new HashSet<>(formal.collision().blocked());
        assertTrue(java.util.Collections.disjoint(expected, footprint()));
        expected.addAll(footprint());
        assertEquals(630, expected.size());
        assertEquals(expected, map.collision().blocked());
        var reach = reachable(formal);
        assertEquals(1110, reach.size());
        reach.removeAll(footprint());
        assertEquals(1098, reach.size());
        assertEquals(reach, reachable(map));
        int changed = 0;
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                var t = new TilePosition(x, y);
                for (var layer : formal.tileLayers()) {
                    int before = gid(formal, layer.name(), t);
                    int wanted = before;
                    if (layer.name().equals("Entities") && footprint().contains(t)) {
                        assertEquals(0, before);
                        wanted = y == 8 ? new int[]{5, 11, 12, 5}[x - 19] : 8;
                    } else if (layer.name().equals("Entities") && facadeGid(x, y) != 0) {
                        assertEquals(8, before);
                        assertFalse(map.collision().isWalkable(t));
                        wanted = facadeGid(x, y);
                    } else if (layer.name().equals("Ground Decoration") && x == 23 && y >= 8 && y <= 12) {
                        assertEquals(0, before);
                        assertTrue(map.collision().isWalkable(t));
                        wanted = 2;
                    }
                    assertEquals(wanted, gid(map, layer.name(), t), layer.name() + "/" + t);
                    if (wanted != before) {
                        changed++;
                    }
                }
            }
        }
        assertEquals(45, changed);
    }

    @Test void walkToWorkshopCannotEnterOrInteractAndOriginalElderHomeStillWorks() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(candidate());
        p.approachInteractionTiles(Set.of(new TilePosition(22, 9)));
        assertEquals(new TilePosition(23, 9), p.player());
        assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
        var flags = java.util.Map.copyOf(p.game.runtime().progress().flags());
        var completed = Set.copyOf(p.game.runtime().progress().completedOnce());
        long silver = p.game.silver();
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(.01, new RuntimeCoordinator.Input(Direction.LEFT, null, false, false, List.of()));
        assertEquals(new TilePosition(23, 9), p.player());
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertNull(p.game.runtime().activeEvent());
        assertEquals("M01", p.map());
        assertEquals(flags, p.game.runtime().progress().flags());
        assertEquals(completed, p.game.runtime().progress().completedOnce());
        assertEquals(silver, p.game.silver());
        p.roundTrip(directory.resolve("workshop-exterior.sav"));
        p.repeatDialogue("zhou", "npc_zhou_default", "修东西");
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.startFamily();
        p.roundTrip(directory.resolve("real-elder-home.sav"));
        assertEquals("M01", p.map());
        assertEquals(new TilePosition(10, 7), p.game.runtime().movement().position("elder"));
    }

    @Test void originalKiteMedicineRewardAndRepairPaymentStillUseRealEvents() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(candidate());
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertEquals(0, p.game.silver());
        p.game.drainResourceFeedback();
        p.talkActor("kite_child", "kite_child_request");
        p.enter("east_exit");
        p.retrieveKite();
        p.enter("west_exit");
        p.talkActor("aunt", "kite_child_return");
        assertEquals(5, p.game.silver());
        assertEquals(List.of(ResourceFeedback.money(5)), p.game.drainResourceFeedback());
        p.talkActor("aunt", "aunt_kite");
        p.talkActor("zhou", "zhou_medicine");
        p.flag("medicine_delivered");
        p.talkActor("aunt", "aunt_medicine_report");
        p.flag("medicine_reported");
        p.roundTrip(directory.resolve("medicine-delivered.sav"));
        p.talkActor("zhou", "kite_repair_pay");
        p.flag("kite_repair_paid");
        assertEquals(3, p.game.silver());
        assertEquals(List.of(ResourceFeedback.money(-2)), p.game.drainResourceFeedback());
        p.roundTrip(directory.resolve("kite-repair-paid.sav"));
        p.repeatDialogue("zhou", "npc_zhou_kite_repair_paid", "料钱");
        p.talkActor("aunt", "kite_repair_tell");
        p.flag("kite_repair_told");
        assertEquals(3, p.game.silver());
        p.roundTrip(directory.resolve("kite-repair-told.sav"));
    }
}
