package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChapterPortalsTest {
    @Test void markersMatchAllEightTransfersAndTheSeparateEndingEvent() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        try (var input = ChapterPortalsTest.class.getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            var chapter = ContentLoader.loadChapterMaps(new InputStreamReader(input, StandardCharsets.UTF_8),
                maps.spatialCatalog());
            var markers = ChapterPortals.collect(chapter, maps.spatialCatalog(), "story_finished");
            assertEquals(9, markers.values().stream().mapToInt(java.util.List::size).sum());
            var village = markers.get("M01");
            var ending = village.stream().filter(ChapterPortals.Marker::ending).findFirst().orElseThrow();
            assertEquals(new TilePosition(44, 14), ending.tile());
            assertEquals("章节结束", ending.label());
            var east = village.stream().filter(m -> m.regionId().equals("east_exit")).findFirst().orElseThrow();
            assertEquals(new TilePosition(44, 17), east.tile());
            assertEquals("东岸近郊", east.label());
            assertFalse(east.ending());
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
