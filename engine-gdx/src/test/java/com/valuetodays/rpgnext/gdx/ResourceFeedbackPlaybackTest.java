package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.content.GameMessage;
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
        assertEquals(List.of(first, second, third), playback.visibleRows().stream().map(ResourceFeedbackPlayback.Row::receipt).toList());
        assertSame(first, playback.visibleRows().get(0).receipt());
        assertSame(second, playback.visibleRows().get(1).receipt());
        assertSame(third, playback.visibleRows().get(2).receipt());
        playback.advance(1.9, List.of());
        assertEquals(3, playback.visibleRows().size());
        playback.advance(.1, List.of());
        assertTrue(playback.visibleRows().isEmpty());
        playback.advance(1, List.of());
        assertNull(playback.current());
    }

    @Test void typedWarningsAndErrorsAreVisibleAlongsideRealReceiptsWithoutReplacingEither() {
        var playback = new ResourceFeedbackPlayback();
        var receipt = ResourceFeedback.money(5);
        var warning = GameMessage.warn("银两不足，无法支付");
        var error = GameMessage.error("错误");
        var info = GameMessage.info("银两已重置为 1 两");
        playback.advance(0, List.of(receipt), List.of());
        assertEquals(GameMessage.success(receipt.text()), playback.message());
        playback.advance(.1, List.of(), List.of(warning, error, info));
        assertSame(receipt, playback.current());
        assertSame(warning, playback.urgentMessage());
        assertSame(info, playback.visibleRows().get(2).message());
        playback.advance(1.8, List.of());
        assertSame(receipt, playback.current());
        assertSame(warning, playback.urgentMessage());
        playback.advance(.1, List.of());
        assertSame(info, playback.message());
        assertNull(playback.current());
        assertSame(warning, playback.urgentMessage());
        playback.advance(.1, List.of());
        assertSame(error, playback.urgentMessage());
        assertNull(playback.message());
        playback.advance(1.9, List.of());
        assertSame(error, playback.urgentMessage());
        playback.clear();
        assertNull(playback.message());
        assertNull(playback.urgentMessage());
    }

    @Test void staggeredRowsExpireIndependentlyAndOverflowReceivesItsOwnFullTwoSeconds() {
        var playback = new ResourceFeedbackPlayback();
        var first = ResourceFeedback.money(5);
        var second = ResourceFeedback.money(10000);
        var third = ResourceFeedback.item("金疮药", 1);
        var fourth = ResourceFeedback.money(-2);
        playback.advance(0, List.of(first));
        playback.advance(.5, List.of(second, third, fourth));
        assertEquals(List.of(first, second, third), playback.visibleRows().stream().map(ResourceFeedbackPlayback.Row::receipt).toList());
        playback.advance(1.5, List.of());
        assertEquals(List.of(second, third, fourth), playback.visibleRows().stream().map(ResourceFeedbackPlayback.Row::receipt).toList());
        playback.advance(.5, List.of());
        assertSame(fourth, playback.current());
        playback.advance(1.49, List.of());
        assertSame(fourth, playback.current());
        playback.advance(.01, List.of());
        assertTrue(playback.visibleRows().isEmpty());
    }

    @Test void fullStackCoalescesIdenticalFeedbackWithoutDroppingCountsOrShorteningTime() {
        var playback = new ResourceFeedbackPlayback();
        var receipt = ResourceFeedback.money(5);
        var warning = GameMessage.warn("银两不足，无法支付");
        playback.advance(0, List.of(receipt, receipt, receipt), List.of(warning));
        playback.advance(1.9, List.of(receipt, receipt), List.of(warning));
        assertEquals(4, playback.visibleRows().size());
        assertEquals(5, playback.visibleRows().stream().filter(row -> receipt.equals(row.receipt()))
            .mapToLong(ResourceFeedbackPlayback.Row::occurrences).sum());
        assertEquals(2, playback.visibleRows().getFirst().occurrences());
        assertEquals("银两不足，无法支付  （2 次）", playback.visibleRows().getFirst().body());
        playback.advance(.1, List.of());
        assertEquals(2, playback.visibleRows().size());
        assertEquals("获得 5 两银子  （3 次）", playback.visibleRows().getLast().body());
        playback.advance(1.9, List.of());
        assertTrue(playback.visibleRows().isEmpty());
    }

    @Test void briefInputHoldIsIndependentOfVisibleTimeAndOnlyForNormalExplorationMessages() {
        var playback = new ResourceFeedbackPlayback();
        var input = new com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input(
            com.valuetodays.rpgnext.core.GridMovement.Direction.UP,
            com.valuetodays.rpgnext.core.GridMovement.Direction.UP, true, true, List.of(), true);
        playback.advance(0, List.of(), List.of(GameMessage.warn("不足"), GameMessage.error("错误")), true);
        assertSame(input, playback.explorationInput(input, false));
        playback.advance(10, List.of(ResourceFeedback.money(5)), List.of(), true);
        var gated = playback.explorationInput(input, false);
        assertTrue(gated.blockPlayerControl());
        assertFalse(gated.interact());
        assertEquals(input.pressed(), gated.pressed());
        assertEquals(input.held(), gated.held());
        assertTrue(gated.confirm());
        assertTrue(gated.cancel());
        assertSame(input, playback.explorationInput(input, true));
        playback.advance(0, List.of(), List.of(), true);
        playback.advance(.49, List.of(), List.of(), true);
        assertTrue(playback.holdingPlayerInput());
        playback.advance(.01, List.of(), List.of(), true);
        assertSame(input, playback.explorationInput(input, false));
        assertNotNull(playback.message());
        playback.advance(0, List.of(ResourceFeedback.money(-2)), List.of(GameMessage.success("完成")), false);
        assertFalse(playback.holdingPlayerInput());
        playback.advance(0, List.of(), List.of(GameMessage.info("重置")), true);
        assertTrue(playback.holdingPlayerInput());
        playback.clear();
        assertFalse(playback.holdingPlayerInput());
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
