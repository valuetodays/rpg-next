package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.event.EventDefinition.TransferMap;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChapterPortalsTest {
    @Test void markersMatchAllFourteenTransfersAndTheSeparateEndingEvent() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        try (var input = ChapterPortalsTest.class.getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            var chapter = ContentLoader.loadChapterMaps(new InputStreamReader(input, StandardCharsets.UTF_8),
                maps.spatialCatalog());
            // Real content contains scripted transfers as well as fourteen physical portals.
            // The former must never be interpreted as floor markers or require ENTER triggers.
            var transfers = chapter.catalog().maps().values().stream()
                .flatMap(map -> map.events().stream()).flatMap(event -> event.actions().stream())
                .filter(TransferMap.class::isInstance).map(TransferMap.class::cast).toList();
            assertEquals(14, transfers.stream().filter(action -> action.nextEvent() == null).count());
            assertTrue(transfers.stream().anyMatch(action -> "next_day_visit".equals(action.nextEvent())));
            var markers = ChapterPortals.collect(chapter, maps.spatialCatalog(), "story_finished");
            assertEquals(15, markers.values().stream().mapToInt(java.util.List::size).sum());
            var village = markers.get("M01");
            var ending = village.stream().filter(ChapterPortals.Marker::ending).findFirst().orElseThrow();
            assertEquals(new TilePosition(44, 14), ending.tile());
            assertEquals("章节出口", ending.label());
            var east = village.stream().filter(m -> m.regionId().equals("east_exit")).findFirst().orElseThrow();
            assertEquals(new TilePosition(44, 17), east.tile());
            assertEquals("东岸近郊", east.label());
            assertFalse(east.ending());
            assertTrue(markers.get("M02").contains(new ChapterPortals.Marker("exit_to_kitchen",
                new TilePosition(19, 14), "临溪客栈·厨房", false)));
            assertTrue(markers.get("M07").contains(new ChapterPortals.Marker("exit_to_inn",
                new TilePosition(9, 1), "临溪客栈", false)));
            assertTrue(village.contains(new ChapterPortals.Marker("elder_home_door",
                new TilePosition(10, 9), "青溪村·老人小屋", false)));
            assertTrue(markers.get("M08").contains(new ChapterPortals.Marker("exit_elder_home",
                new TilePosition(1, 2), "青溪村", false)));
            assertTrue(village.contains(new ChapterPortals.Marker("equipment_shop_door",
                new TilePosition(34, 8), "青溪装备铺", false)));
            assertTrue(markers.get("M09").contains(new ChapterPortals.Marker("exit_equipment_shop",
                new TilePosition(1, 3), "青溪村", false)));
            assertEquals(1, markers.values().stream().flatMap(java.util.List::stream)
                .filter(ChapterPortals.Marker::ending).count());
        }
        assertTrue(StoryFont.UI_TEXT.contains(ChapterPortals.ENDING_MESSAGE));
        assertEquals("敬请期待第二章", ChapterPortals.ENDING_MESSAGE);
    }

    @Test void rotationUsesElapsedTimeAndWraps() {
        float angle = 0;
        for (int i = 0; i < 120; i++) {
            angle = ChapterPortals.advanceAngle(angle, 1f / 60);
        }
        assertEquals(ChapterPortals.advanceAngle(0, 2), angle, .01f);
        assertEquals(5f, ChapterPortals.advanceAngle(350f, 1f / 3), .01f);
    }
}
