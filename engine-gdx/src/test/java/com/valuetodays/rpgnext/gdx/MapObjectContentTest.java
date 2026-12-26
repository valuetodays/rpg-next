package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog.Definition;
import com.valuetodays.rpgnext.core.event.EventDefinition.TaskHint;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class MapObjectContentTest {
    @TempDir Path directory;

    /** Isolated external copy: exercise the old no-object shape and independent image/decoration parsing. */
    private record Fixture(Path root, Path chapter, String config, TilePosition tile) {}

    private Fixture fixture(String name) throws Exception {
        var root = directory.resolve(name);
        HistoricalV20.export(root);
        var baseline = StoryContentBundle.load(root);
        assertEquals(List.of("q02_herb"), baseline.chapter().objects().definitions().stream().map(Definition::id).toList());
        var tile = baseline.chapter().catalog().map("M04").regions().get("q02_herb").tiles().iterator().next();
        var chapter = root.resolve(baseline.manifest().chapter());
        var prefix = "map.M04.object.test_collect.";
        // Bundled resources may retain CRLF on Windows; match configuration lines independent of checkout EOL.
        String current = Files.readString(chapter).replace("\r\n", "\n");
        String legacy = current.replace("""
            map.M04.objects=q02_herb
            map.M04.object.q02_herb.tile=17,8
            map.M04.object.q02_herb.collision=MAP
            map.M04.object.q02_herb.event=q02_collect
            """, "");
        assertNotEquals(current, legacy, "Formal object declaration must be removed in this isolated fixture");
        Files.writeString(chapter, legacy);
        assertTrue(StoryContentBundle.load(root).chapter().objects().definitions().isEmpty());
        String config = legacy + "\nmap.M04.objects=test_collect,test_decor\n"
            + prefix + "tile=" + tile.x() + "," + tile.y() + "\n"
            + prefix + "event=q02_collect\n"
            + prefix + "image=object_test\n"
            + prefix + "collision=MAP\n"
            + "map.M04.object.test_decor.tile=0,0\n"
            + "map.M04.object.test_decor.conditions=FLAG_TRUE:q02_clue\n"
            + "map.M04.object.test_decor.collision=MAP\n";
        Files.writeString(chapter, config);
        var art = root.resolve(baseline.manifest().art());
        // Reference an existing, authorized placeholder atlas region; no new formal art.
        Files.writeString(art, Files.readString(art) + "\nstaticImages=object_test\n"
            + "staticImage.object_test.image=actors/temporary-roles.png\n"
            + "staticImage.object_test.size=96,2304\n"
            + "staticImage.object_test.region=0,0,32,64\n"
            + "staticImage.object_test.drawSize=16,32\n"
            + "staticImage.object_test.anchor=8,0\n");
        return new Fixture(root, chapter, config, tile);
    }

    @Test void externalObjectFollowsRealQuestActivationDialogueCompletionAndSave() throws Exception {
        var fixture = fixture("external-map-object");
        var bundle = StoryContentBundle.load(fixture.root());
        assertEquals(2, bundle.chapter().objects().definitions().size());
        var draw = bundle.staticImages().anchored("object_test", 10, 20);
        assertEquals(16f, draw.width());
        assertEquals(32f, draw.height());
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        p.door("east_exit", "M04", "player");
        var object = p.game.visibleMapObjects().stream().filter(o -> o.id().equals("test_collect")).findFirst().orElseThrow();
        assertEquals(fixture.tile(), object.tile());
        assertEquals("object_test", object.imageId());
        assertEquals(List.of("test_collect", "test_decor"), ids(p));
        var before = p.game.snapshot();
        assertEquals(List.of("test_collect", "test_decor"), ids(p));
        assertEquals(before, p.game.snapshot());
        p.roundTrip(directory.resolve("object-visible.sav"));
        assertEquals(List.of("test_collect", "test_decor"), ids(p));
        p.interactRegion("q02_herb");
        p.expectEvent("q02_collect");
        assertTrue(ids(p).contains("test_collect"), "A started dialogue does not consume a map object");
        p.drain(runtime -> assertTrue(ids(p).contains("test_collect")));
        assertEquals(List.of("test_decor"), ids(p));
        p.flag("q02_collected");
        p.roundTrip(directory.resolve("object-collected.sav"));
        assertEquals(List.of("test_decor"), ids(p));
        p.door("west_exit", "M01", "from_m04");
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.door("east_exit", "M04", "player");
        assertEquals(List.of("test_decor"), ids(p));
        assertEquals(java.util.Set.of("q02_herb", "warehouse_supply_chest"), java.util.Set.copyOf(StoryContentBundle.load((Path) null).chapter().objects().definitions().stream().map(Definition::id).toList()));
    }

    @Test void externalObjectParserRejectsInvalidImageEventTileGuardAndCollision() throws Exception {
        var f = fixture("invalid-map-object");
        var config = f.config();
        assertEquals(2, StoryContentBundle.load(f.root()).chapter().objects().definitions().size());
        var prefix = "map.M04.object.test_collect.";
        for (String invalid : List.of(
            config.replace(prefix + "image=object_test", prefix + "image=missing"),
            config.replace(prefix + "event=q02_collect", prefix + "event=missing"),
            config.replace(prefix + "tile=" + f.tile().x() + "," + f.tile().y(), prefix + "tile=-1,0"),
            config.replace("map.M04.object.test_decor.conditions=FLAG_TRUE:q02_clue",
                "map.M04.object.test_decor.conditions=FLAG_TRUE:object_unwritten_flag"),
            config.replace(prefix + "collision=MAP", prefix + "collision=DYNAMIC_BLOCK"))) {
            assertNotEquals(config, invalid);
            Files.writeString(f.chapter(), invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(f.root()));
        }
    }

    @Test void bundledHerbAppearsOnlyWhenCollectibleAndNeverRegrowsAfterCollectionOrDelivery() throws Exception {
        verifyHerb(StoryContentBundle.load((Path) null), null);
    }

    @Test void candidateHerbUsesItsOwnWorldSpriteForTheSameQuestLifecycle() throws Exception {
        verifyHerb(HerbCandidateTest.candidate(directory.resolve("candidate")), "white_edge_herb");
    }

    private void verifyHerb(StoryContentBundle bundle, String expectedImage) throws Exception {
        var anchor = new TilePosition(17, 8);
        var collect = new EventKey("M04", "q02_collect");
        var definitions = bundle.chapter().objects().definitions();
        assertEquals(2, definitions.size());
        var herb = definitions.stream().filter(d -> d.id().equals("q02_herb")).findFirst().orElseThrow();
        assertEquals("M04", herb.mapId());
        assertEquals("q02_herb", herb.id());
        assertEquals(anchor, herb.tile());
        assertEquals("q02_collect", herb.eventId());
        assertEquals(expectedImage, herb.imageId());
        assertTrue(herb.conditions().isEmpty());
        assertEquals(java.util.Set.of(anchor), bundle.chapter().catalog().map("M04").regions().get("q02_herb").tiles());

        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        assertTrue(ids(p).isEmpty());
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        assertTrue(ids(p).isEmpty());
        assertTrue(p.game.taskMarkers().stream().noneMatch(marker -> marker.eventId().equals("q02_collect")));
        p.interactRegion("q02_herb");
        assertNull(p.game.runtime().activeEvent());
        p.roundTrip(directory.resolve("herb-hidden.sav"));
        assertTrue(ids(p).isEmpty());
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("net_mender", "q02_clue");
        assertTrue(ids(p).isEmpty());
        p.door("east_exit", "M04", "player");
        assertEquals(List.of(herb), p.game.visibleMapObjects());
        var marker = p.game.taskMarkers().stream().filter(it -> it.eventId().equals("q02_collect")).findFirst().orElseThrow();
        assertEquals(TaskHint.SIDE, marker.kind());
        assertEquals(anchor, marker.anchor());
        assertFalse(marker.actorAnchor());
        var before = p.game.snapshot();
        assertEquals(List.of(herb), p.game.visibleMapObjects());
        assertEquals(before, p.game.snapshot());
        p.roundTrip(directory.resolve("herb-visible.sav"));
        assertEquals(List.of(herb), p.game.visibleMapObjects());
        var silver = p.game.silver();
        var bag = p.game.bag();
        p.interactRegion("q02_herb");
        p.expectEvent("q02_collect");
        p.drain(runtime -> {
            assertEquals(List.of(herb), p.game.visibleMapObjects());
            assertFalse(runtime.progress().completedOnce().contains(collect));
        });
        assertTrue(ids(p).isEmpty());
        assertTrue(p.game.runtime().progress().completedOnce().contains(collect));
        p.flag("q02_collected");
        assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q02_herb")).count());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertTrue(p.game.taskMarkers().stream().noneMatch(it -> it.eventId().equals("q02_collect")));
        p.interactRegion("q02_herb");
        assertNull(p.game.runtime().activeEvent());
        p.roundTrip(directory.resolve("herb-collected.sav"));
        assertTrue(ids(p).isEmpty());
        p.door("west_exit", "M01", "from_m04");
        p.door("east_exit", "M04", "player");
        assertTrue(ids(p).isEmpty());
        p.door("west_exit", "M01", "from_m04");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_deliver");
        p.flag("q02_delivered");
        assertTrue(p.game.storyItems().stream().noneMatch(item -> item.id().equals("q02_herb")));
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        assertTrue(ids(p).isEmpty());
        assertTrue(p.game.taskMarkers().stream().noneMatch(it -> it.eventId().equals("q02_collect")));
        p.roundTrip(directory.resolve("herb-delivered.sav"));
        assertTrue(ids(p).isEmpty());
    }

    private static List<String> ids(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.visibleMapObjects().stream().map(Definition::id).toList();
    }
}
