package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChapterOneGameSessionTest {
    @Test
    void gameSessionUsesChapterTiledCatalogAndRetainsExistingGameSystems() throws Exception {
        var baseContent = loadBaseContent();
        var maps = ChapterOneTiledMaps.load();
        var chapterContent = loadChapterContent(maps);
        var session = GameSession.forChapter(baseContent, chapterContent);

        session.newGame();

        assertEquals(GameSession.Mode.EXPLORING, session.mode());
        assertEquals("M01", session.runtime().map().id());
        assertEquals("青溪村", session.mapView().name());
        assertEquals("沈舟", session.playerName());
        assertNotNull(session.hero());
        assertNotNull(session.bag());
        assertTrue(session.canSave());

        var snapshot = session.snapshot();
        var restored = GameSession.forChapter(baseContent, chapterContent);
        restored.restore(snapshot);

        assertEquals(GameSession.Mode.EXPLORING, restored.mode());
        assertEquals("M01", restored.runtime().map().id());
        assertEquals("青溪村", restored.mapView().name());
        assertEquals(session.hero().hp(), restored.hero().hp());
        assertEquals(session.bag(), restored.bag());
    }

    private static com.valuetodays.rpgnext.core.content.ContentPack loadBaseContent() throws Exception {
        try (InputStream input = ChapterOneGameSessionTest.class
            .getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return ContentLoader.load(reader);
            }
        }
    }

    private static com.valuetodays.rpgnext.core.content.ChapterOneMapContent loadChapterContent(
        ChapterOneTiledMaps maps) throws Exception {
        try (InputStream input = ChapterOneGameSessionTest.class
            .getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return ContentLoader.loadChapterMaps(reader, maps.spatialCatalog());
            }
        }
    }
}
