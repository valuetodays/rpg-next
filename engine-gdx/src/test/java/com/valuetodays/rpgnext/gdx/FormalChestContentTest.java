package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FormalChestContentTest {
    @TempDir Path directory;
    private static final String ID = "warehouse_supply_chest";
    private static final TilePosition TILE = new TilePosition(5, 5);
    private static final EventKey KEY = new EventKey("M05", ID);
    private static final Map<String, String> V20_BLOBS = Map.ofEntries(
        Map.entry("content/chapter-01-map-content.properties", "c0efe8317d769b0befcff31a52391339bfeb9755"),
        Map.entry("actors/temporary-roles.png", "bc00a3874cd7490f91494e4d16cff9f310422f8a"),
        Map.entry("content-pack.properties", "006a2a7dae90c7229733e6b82a0f1824ded078ac"),
        Map.entry("content/chapter-01-base.properties", "dd69c2c752c4ef16582d96eae815461c0e4fb5a2"),
        Map.entry("content/chapter-01-story-art.properties", "90c37316d3ce4ee0860bab6179b3e3ddaca2e7f0"),
        Map.entry("content/encounters.json", "e3131a7ff682a80dc5233b6321776344d9eb2978"),
        Map.entry("content/growth.json", "20d3c9050e720570f91fd224e4f486971a9513ee"),
        Map.entry("content/items.json", "2003159213af3fd10d8e38f59952834531ff54cf"),
        Map.entry("content/opening.properties", "2117628e5227df98f39902293246cdba9012cc30"),
        Map.entry("content/skills.json", "ae16878080de058b21d8dee29c2e8f2b6382db94"),
        Map.entry("maps/chapter-01/m01-qingxi-village.tmj", "1b0f1551e1af502cca21e3cff99246f78013711f"),
        Map.entry("maps/chapter-01/m02-linxi-inn.tmj", "75106660b9be7bb82edcb1eb5fe534b1139ba901"),
        Map.entry("maps/chapter-01/m03-pharmacy.tmj", "3e940b7ef5326e552bab68acbfcc51ee5b7e61cf"),
        Map.entry("maps/chapter-01/m04-east-bank.tmj", "b36862d1329a72585b680a597b6e056c3f4fc29b"),
        Map.entry("maps/chapter-01/m05-old-warehouse.tmj", "8128540555ac8cb3cfc290aace49495d1061463d"),
        Map.entry("maps/chapter-01/m07-inn-kitchen.tmj", "c811e48a1ea297efd1e0da4dfcb6066f93b125d9"),
        Map.entry("maps/chapter-01/m08-elder-home.tmj", "d4c57c3e1488ec5dc824fe566624e7bac77ab143"),
        Map.entry("maps/chapter-01/m09-equipment-shop.tmj", "3ad461841fc9edcaf1fbb089a28b3e29cb8cc1d2"),
        Map.entry("tilesets/chapter-01-blockout.png", "33895d21e815faf444b9d3b010e623b5da616218"),
        Map.entry("tilesets/chapter-01-blockout.tsj", "4358a98423aa6586e6dcbf9c6a049bc62bb1a849"));
    private static final Set<String> CHANGED = Set.of("content-pack.properties",
        "content/chapter-01-map-content.properties", "maps/chapter-01/m05-old-warehouse.tmj");

    private static String gitBlob(byte[] bytes) throws Exception {
        var digest = MessageDigest.getInstance("SHA-1");
        digest.update(("blob " + bytes.length + "\0").getBytes(StandardCharsets.US_ASCII));
        return HexFormat.of().formatHex(digest.digest(bytes));
    }

    @Test void frozenV20AndV21OnlyChangeThreeManifestFilesAndOneMapTile() throws Exception {
        var old = HistoricalV20.load();
        var current = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v20", old.manifest().revision());
        assertEquals("chapter-01-classified-v21", current.manifest().revision());
        assertEquals(V20_BLOBS.keySet(), new HashSet<>(old.manifest().files()));
        assertEquals(V20_BLOBS.keySet(), new HashSet<>(current.manifest().files()));
        var source = StoryContentBundle.bundled(getClass().getClassLoader());
        for (var entry : V20_BLOBS.entrySet()) {
            try (var before = HistoricalV20.source().open(entry.getKey()); var after = source.open(entry.getKey())) {
                byte[] raw = before.readAllBytes();
                byte[] live = after.readAllBytes();
                String hash = gitBlob(raw);
                if (!hash.equals(entry.getValue()) && !entry.getKey().endsWith(".png")) {
                    hash = gitBlob(new String(raw, StandardCharsets.UTF_8).replace("\r\n", "\n").getBytes(StandardCharsets.UTF_8));
                }
                assertEquals(entry.getValue(), hash, entry.getKey());
                if (!CHANGED.contains(entry.getKey())) {
                    assertArrayEquals(raw, live, entry.getKey());
                } else {
                    assertFalse(java.util.Arrays.equals(raw, live), entry.getKey());
                }
            }
        }
        var before = old.maps().map("M05");
        var after = current.maps().map("M05");
        assertEquals(before.collision(), after.collision());
        assertFalse(after.collision().isWalkable(TILE));
        assertTrue(after.collision().isWalkable(new TilePosition(5, 4)));
        assertEquals(before.actors(), after.actors());
        assertEquals(before.spawns(), after.spawns());
        var regions = new HashMap<>(after.regions());
        assertEquals(Set.of(TILE), regions.remove(ID).tiles());
        assertEquals(before.regions(), regions);
        assertEquals(before.triggers(), after.triggers().stream().filter(t -> !t.regionId().equals(ID)).toList());
        assertEquals(before.objectLayers().get("Collision"), after.objectLayers().get("Collision"));
        for (int i = 0; i < before.tileLayers().size(); i++) {
            var layer = before.tileLayers().get(i);
            var expected = layer.data();
            if (layer.name().equals("Entities")) {
                int index = (before.height() - 1 - TILE.y()) * before.width() + TILE.x();
                assertEquals(12, expected[index]);
                expected[index] = 0;
            }
            assertArrayEquals(expected, after.tileLayers().get(i).data(), layer.name());
        }
        assertEquals(Set.of("q02_herb", ID), Set.copyOf(current.chapter().objects().definitions().stream().map(MapObjectCatalog.Definition::id).toList()));
        var chest = current.chapter().objects().definitions().stream().filter(o -> o.id().equals(ID)).findFirst().orElseThrow();
        assertEquals(MapObjectCatalog.Kind.CHEST, chest.kind());
        assertEquals("M05", chest.mapId());
        assertEquals(TILE, chest.tile());
        assertEquals(ID, chest.eventId());
    }

    private static void enterWarehouse(ChapterOnePlaythroughTest.Playthrough p) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        p.door("warehouse_door", "M05", "player");
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
        p.approachInteractionTiles(Set.of(TILE));
        assertTrue(p.game.canSave());
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
    }

    private static void chest(ChapterOnePlaythroughTest.Playthrough p, boolean opened) {
        var objects = p.game.visibleMapObjects();
        assertEquals(1, objects.size());
        var definition = objects.getFirst();
        assertEquals(ID, definition.id());
        assertEquals(opened, p.game.mapObjectOpened(definition));
        assertEquals(opened, p.game.runtime().progress().completedOnce().contains(KEY));
        assertEquals(!opened, p.game.lootMarkers().stream().anyMatch(m -> m.id().equals(ID)));
    }

    @Test void actualInstalledV20SaveUpgradesOpensOnceAndRollsBackOriginal() throws Exception {
        Path home = directory.resolve("home");
        assertEquals(HistoricalV20.REVISION, HistoricalV20.installAndActivate(home, directory.resolve("source-v20")));
        var old = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        enterWarehouse(old);
        var original = old.game.snapshot();
        Path originalPath = directory.resolve("original-v20.sav");
        SaveFile.write(originalPath, original);
        byte[] originalBytes = Files.readAllBytes(originalPath);
        Path root = directory.resolve("source-v21");
        StoryContentBundle.exportBundled(root);
        String revision = ContentInstallation.install(home, root);
        assertEquals("chapter-01-classified-v21", revision);
        ContentInstallation.activate(home, revision);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        p.game.restore(SaveFile.read(originalPath));
        p.speed();
        assertEquals(original, p.game.snapshot());
        chest(p, false);
        p.roundTrip(directory.resolve("closed.sav"));
        p.game.drainResourceFeedback();
        p.interactRegion(ID);
        chest(p, true);
        assertEquals(original.bag().add("herb", 1), p.game.bag());
        assertEquals(original.silver(), p.game.silver());
        assertEquals(original.world().flags(), p.game.snapshot().world().flags());
        var expected = new HashSet<>(original.world().completedOnce());
        expected.add(KEY);
        assertEquals(expected, p.game.snapshot().world().completedOnce());
        assertEquals(List.of(ResourceFeedback.item("金疮药", 1)), p.game.drainResourceFeedback());
        Path openedPath = directory.resolve("opened.sav");
        p.roundTrip(openedPath);
        p.door("exit_to_m04", "M04", "from_warehouse");
        p.door("warehouse_door", "M05", "player");
        p.interactRegion(ID);
        chest(p, true);
        assertEquals(original.bag().add("herb", 1), p.game.bag());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertArrayEquals(originalBytes, Files.readAllBytes(originalPath));
        ContentInstallation.activate(home, HistoricalV20.REVISION);
        var rollback = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        rollback.game.restore(SaveFile.read(originalPath));
        assertEquals(original, rollback.game.snapshot());
        assertThrows(IllegalArgumentException.class, () -> rollback.game.restore(SaveFile.read(openedPath)));
        assertEquals(original, rollback.game.snapshot());
    }

    @Test void fullInventoryDoesNotConsumeChestAndCanRetryAfterSpaceIsAvailable() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        enterWarehouse(p);
        var before = p.game.snapshot();
        var full = before.bag().add("herb", Inventory.LIMIT - before.bag().count("herb"));
        p.game.restore(new GameSave(before.world(), before.characters(), full, before.silver(), before.leaderScopes()));
        p.speed();
        p.game.drainResourceFeedback();
        p.interactRegion(ID);
        chest(p, false);
        assertEquals(full, p.game.bag());
        assertEquals(before.silver(), p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.roundTrip(directory.resolve("full.sav"));
        chest(p, false);
        p.game.restore(before);
        p.speed();
        p.interactRegion(ID);
        chest(p, true);
        assertEquals(before.bag().add("herb", 1), p.game.bag());
        assertEquals(List.of(ResourceFeedback.item("金疮药", 1)), p.game.drainResourceFeedback());
        p.game.newGame();
        p.speed();
        enterWarehouse(p);
        chest(p, false);
    }
}
