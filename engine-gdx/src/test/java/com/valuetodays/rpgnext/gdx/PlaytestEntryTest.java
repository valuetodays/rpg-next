package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PlaytestEntryTest {
    @Test void shortcutsAreExactAndOrdinaryStartsHaveNoSnapshot() {
        assertEquals(11, PlaytestEntry.ALL.size());
        for (int i = 1; i <= 11; i++) {
            var entry = PlaytestEntry.parse(new String[] {"--checkpoint=" + (i < 10 ? "0" : "") + i});
            assertSame(PlaytestEntry.ALL.get(i - 1), entry);
            assertEquals(i == 1 || i == 11, entry.map() == null);
        }
        for (var bad : List.of("01", "--checkpoint=1", "--checkpoint=00", "--checkpoint=12", "--checkpoint=../")) {
            assertThrows(IllegalArgumentException.class, () -> PlaytestEntry.parse(new String[] {bad}));
        }
        assertThrows(IllegalArgumentException.class,
            () -> PlaytestEntry.parse(new String[] {"--checkpoint=02", "--check"}));
    }

    @Test void integratedReplayResumesEverySafePointAndStillReachesEnding(@TempDir Path root) throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var work = root.resolve("route");
        var saves = PlaytestEntry.prepare(bundle, work);
        assertEquals(Set.of(2, 3, 4, 5, 6, 7, 8, 9, 10), saves.keySet());
        for (var entry : saves.entrySet()) {
            var fresh = GameSession.forChapter(bundle.base(), bundle.chapter());
            var point = SaveFile.read(work.resolve("point-" + entry.getKey() + ".sav"));
            assertEquals(entry.getValue(), point);
            PlaytestEntry.resume(fresh, point);
            assertTrue(fresh.canSave());
            assertNull(fresh.runtime().activeEvent());
            assertFalse(fresh.completed());
            assertEquals(entry.getKey() <= 3 ? 1 : 2, fresh.party().size());
            assertThrows(IllegalStateException.class, () -> PlaytestEntry.resume(fresh, point));
        }
        assertNotEquals(Boolean.TRUE, saves.get(2).world().flags().get("child_helped"));
        assertNotEquals(Boolean.TRUE, saves.get(3).world().flags().get("night_scene_done"));
        assertNotEquals(Boolean.TRUE, saves.get(8).world().flags().get("warehouse_resolved"));
        assertEquals(Boolean.TRUE, saves.get(9).world().flags().get("warehouse_resolved"));
    }
}
