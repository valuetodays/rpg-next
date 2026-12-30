package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** An isolated external pack, not a formal treasure placement or a debug-room migration. */
class ChestObjectContentTest {
    @TempDir Path directory;
    private static final String EVENT = "fixture_chest";
    private static final String PREFIX = "map.M04.object.fixture_chest.";
    private static final EventKey KEY = new EventKey("M04", EVENT);
    private static final List<ResourceFeedback> RECEIPTS = List.of(
        ResourceFeedback.item("金疮药", 1), ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(7));

    private record Fixture(Path root, Path chapter, String configuration) {}

    private Fixture fixture(String name, boolean images) throws Exception {
        var root = directory.resolve(name);
        HistoricalV20.export(root);
        var manifest = StoryContentBundle.load(root).manifest();
        var chapter = root.resolve(manifest.chapter());
        var source = Files.readString(chapter).replace("\r\n", "\n");
        // Reuse the single-tile region only in this copy; the production herb remains unchanged.
        var legacy = source.replace("""
            map.M04.objects=q02_herb
            map.M04.object.q02_herb.tile=17,8
            map.M04.object.q02_herb.collision=MAP
            map.M04.object.q02_herb.event=q02_collect
            """, "");
        assertNotEquals(source, legacy);
        var configuration = legacy.replace(",q02_collect\n", ",q02_collect,fixture_chest\n") + """

            map.M04.objects=fixture_chest
            map.M04.object.fixture_chest.tile=17,8
            map.M04.object.fixture_chest.collision=MAP
            map.M04.object.fixture_chest.kind=CHEST
            map.M04.object.fixture_chest.event=fixture_chest
            map.M04.event.fixture_chest.triggers=REGION:q02_herb
            map.M04.event.fixture_chest.conditions=FLAG_TRUE:investigation_open
            map.M04.event.fixture_chest.actions=1
            map.M04.event.fixture_chest.action.1.type=LOOT
            map.M04.event.fixture_chest.action.1.items=herb:1;tonic:1
            map.M04.event.fixture_chest.action.1.silver=7
            map.M04.event.fixture_chest.repeat=ONCE
            map.M04.event.fixture_chest.priority=1000
            map.M04.event.fixture_chest.lock=ALL
            """;
        if (images) {
            configuration += PREFIX + "image=closed_probe\n" + PREFIX + "openedImage=opened_probe\n";
            var art = root.resolve(manifest.art());
            // Existing placeholder atlas is only a resource-reference test, not chest art.
            Files.writeString(art, Files.readString(art) + """
                
                staticImages=closed_probe,opened_probe
                staticImage.closed_probe.image=actors/temporary-roles.png
                staticImage.closed_probe.size=96,2304
                staticImage.closed_probe.region=0,0,32,64
                staticImage.closed_probe.drawSize=16,32
                staticImage.closed_probe.anchor=8,0
                staticImage.opened_probe.image=actors/temporary-roles.png
                staticImage.opened_probe.size=96,2304
                staticImage.opened_probe.region=32,0,32,64
                staticImage.opened_probe.drawSize=16,32
                staticImage.opened_probe.anchor=8,0
                """);
        }
        Files.writeString(chapter, configuration);
        return new Fixture(root, chapter, configuration);
    }

    private ChapterOnePlaythroughTest.Playthrough enter(Fixture fixture) throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(fixture.root()));
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        return p;
    }

    private MapObjectCatalog.Definition assertChest(ChapterOnePlaythroughTest.Playthrough p, boolean opened) {
        var objects = p.game.visibleMapObjects();
        assertEquals(1, objects.size());
        var chest = objects.getFirst();
        assertEquals("fixture_chest", chest.id());
        assertEquals(MapObjectCatalog.Kind.CHEST, chest.kind());
        assertEquals(new TilePosition(17,8), chest.tile());
        assertEquals(opened, p.game.mapObjectOpened(chest));
        assertEquals(opened, p.game.runtime().progress().completedOnce().contains(KEY));
        assertEquals(!opened, p.game.lootMarkers().stream().anyMatch(it -> EVENT.equals(it.id())));
        return chest;
    }

    @Test void successfulChestStaysAsOpenedAcrossMapLoadDiskSaveAndRepeatedE() throws Exception {
        var p = enter(fixture("opened-chest", true));
        var chest = assertChest(p, false);
        assertEquals("closed_probe", chest.imageFor(false));
        var snapshot = p.game.snapshot();
        assertChest(p, false);
        assertEquals(snapshot, p.game.snapshot());
        boolean walkable = p.game.runtime().map().collision().isWalkable(chest.tile());
        p.roundTrip(directory.resolve("unopened.sav"));
        assertChest(p, false);
        var before = p.game.snapshot();
        p.game.drainResourceFeedback();
        p.interactRegion("q02_herb");
        chest = assertChest(p, true);
        assertEquals("opened_probe", chest.imageFor(true));
        assertEquals(before.bag().add("herb", 1).add("tonic", 1), p.game.bag());
        assertEquals(before.silver() + 7, p.game.silver());
        assertEquals(RECEIPTS, p.game.drainResourceFeedback());
        assertEquals(walkable, p.game.runtime().map().collision().isWalkable(chest.tile()));
        var reward = p.game.snapshot();
        p.interactRegion("q02_herb");
        assertChest(p, true);
        assertEquals(reward.bag(), p.game.bag());
        assertEquals(reward.silver(), p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.roundTrip(directory.resolve("opened.sav"));
        assertChest(p, true);
        p.door("west_exit", "M01", "from_m04");
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.door("east_exit", "M04", "player");
        assertChest(p, true);
        p.interactRegion("q02_herb");
        assertEquals(reward.bag(), p.game.bag());
        assertEquals(reward.silver(), p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.game.newGame();
        p.speed();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        assertChest(p, false);
    }

    private void resources(ChapterOnePlaythroughTest.Playthrough p, Inventory bag, long silver) {
        var before = p.game.snapshot();
        p.game.restore(new GameSave(before.world(), before.characters(), bag, silver, before.leaderScopes()));
        p.speed();
    }

    @Test void fullInventoryAndSilverOverflowKeepWholeRewardAndClosedChestRetryable() throws Exception {
        var p = enter(fixture("failure-chest", false));
        var before = p.game.snapshot();
        var full = before.bag().add("tonic", Inventory.LIMIT - before.bag().count("tonic"));
        // Fault injection through ordinary validated save restoration (no completion flags changed).
        resources(p, full, before.silver());
        p.interactRegion("q02_herb");
        assertChest(p, false);
        assertEquals(full, p.game.bag());
        assertEquals(before.silver(), p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertTrue(p.game.notice().contains("背包已满"));
        p.roundTrip(directory.resolve("failed-full.sav"));
        assertChest(p, false);
        resources(p, before.bag(), GameSession.SILVER_LIMIT);
        p.interactRegion("q02_herb");
        assertChest(p, false);
        assertEquals(before.bag(), p.game.bag());
        assertEquals(GameSession.SILVER_LIMIT, p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.roundTrip(directory.resolve("failed-overflow.sav"));
        assertChest(p, false);
        resources(p, before.bag(), before.silver());
        p.interactRegion("q02_herb");
        assertChest(p, true);
        assertEquals(before.bag().add("herb", 1).add("tonic", 1), p.game.bag());
        assertEquals(before.silver() + 7, p.game.silver());
        assertEquals(RECEIPTS, p.game.drainResourceFeedback());
    }

    @Test void externalChestRejectsNonLootAndInvalidOpenedImageWithoutChangingFormalPack() throws Exception {
        var fixture = fixture("invalid-chest", true);
        assertEquals(MapObjectCatalog.Kind.CHEST, StoryContentBundle.load(fixture.root()).chapter().objects().definitions().getFirst().kind());
        var configuration = fixture.configuration();
        for (String invalid : List.of(
            configuration.replace(PREFIX + "event=fixture_chest", PREFIX + "event=q02_collect"),
            configuration.replace(PREFIX + "openedImage=opened_probe", PREFIX + "openedImage=missing"),
            configuration.replace(PREFIX + "kind=CHEST", PREFIX + "kind=OBJECT"),
            configuration.replace(PREFIX + "kind=CHEST", PREFIX + "kind=UNKNOWN"))) {
            assertNotEquals(configuration, invalid);
            Files.writeString(fixture.chapter(), invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(fixture.root()));
        }
        var formal = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", formal.manifest().revision());
        assertEquals(java.util.Set.of("q02_herb", "warehouse_supply_chest"), java.util.Set.copyOf(formal.chapter().objects().definitions().stream().map(MapObjectCatalog.Definition::id).toList()));
    }
}
