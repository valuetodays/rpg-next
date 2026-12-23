package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourceFeedbackPlaybackTest {
    @Test void labelsUseCommittedAmountsAndTheSameItemAndMoneyVocabulary() {
        assertEquals("获得 5 两银子", ResourceFeedback.money(5).text());
        assertEquals("花费 2 两银子", ResourceFeedback.money(-2).text());
        assertEquals("获得物品：金疮药 ×3", ResourceFeedback.item("金疮药", 3).text());
        assertEquals("交付物品：金疮药 ×1", ResourceFeedback.item("金疮药", -1).text());
        assertTrue(ResourceFeedback.money(5).gain());
        assertFalse(ResourceFeedback.money(-2).gain());
        assertThrows(IllegalArgumentException.class, () -> ResourceFeedback.money(0));
        assertThrows(IllegalArgumentException.class, () -> ResourceFeedback.money(Long.MIN_VALUE));
        assertEquals("获得 " + Long.MAX_VALUE + " 两银子", ResourceFeedback.money(Long.MAX_VALUE).text());
    }

    @Test void playbackShowsIdenticalReceiptsSeparatelyAndExpiresWithoutInput() {
        var playback = new ResourceFeedbackPlayback();
        var first = ResourceFeedback.money(-2);
        var second = ResourceFeedback.money(-2);
        var third = ResourceFeedback.item("金疮药", 1);
        playback.advance(10, List.of(first, second, third));
        assertSame(first, playback.current());
        playback.advance(1.7, List.of());
        assertSame(first, playback.current());
        playback.advance(.1, List.of());
        assertSame(second, playback.current());
        playback.advance(5, List.of());
        assertSame(third, playback.current());
        playback.advance(1.8, List.of());
        assertNull(playback.current());
        playback.advance(1, List.of());
        assertNull(playback.current());
    }

    @Test void clearedPresentationCannotReplayOnRestoreOrContextChange() {
        var playback = new ResourceFeedbackPlayback();
        playback.advance(0, List.of(ResourceFeedback.money(5), ResourceFeedback.money(-2)));
        assertNotNull(playback.current());
        playback.clear();
        playback.advance(2, List.of());
        assertNull(playback.current());
        assertThrows(IllegalArgumentException.class, () -> playback.advance(Double.NaN, List.of()));
        var fresh = ResourceFeedback.money(1);
        playback.advance(0, List.of(fresh));
        assertSame(fresh, playback.current());
    }
}
