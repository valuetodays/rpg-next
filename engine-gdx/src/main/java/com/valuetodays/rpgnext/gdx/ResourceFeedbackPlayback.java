package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameMessage;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import java.util.ArrayDeque;
import java.util.List;

/** Transient typed notifications. A warning/error can appear without replacing a receipt. */
final class ResourceFeedbackPlayback {
    static final double DURATION_SECONDS = 2.0;
    private record Entry(GameMessage message, ResourceFeedback receipt) {}

    private static final class Lane {
        private final ArrayDeque<Entry> pending = new ArrayDeque<>();
        private Entry current;
        private double remaining;

        void advance(double seconds) {
            if (current != null) {
                remaining = Math.max(0, remaining - seconds);
                if (remaining <= 1e-9) {
                    current = null;
                }
            }
            if (current == null && !pending.isEmpty()) {
                current = pending.removeFirst();
                remaining = DURATION_SECONDS;
            }
        }

        void clear() {
            pending.clear();
            current = null;
            remaining = 0;
        }
    }

    private final Lane normal = new Lane();
    private final Lane urgent = new Lane();

    ResourceFeedback current() {
        return normal.current == null ? null : normal.current.receipt();
    }

    GameMessage message() {
        return normal.current == null ? null : normal.current.message();
    }

    GameMessage urgentMessage() {
        return urgent.current == null ? null : urgent.current.message();
    }

    void advance(double seconds, List<ResourceFeedback> fresh) {
        advance(seconds, fresh, List.of());
    }

    void advance(double seconds, List<ResourceFeedback> fresh, List<GameMessage> messages) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid feedback elapsed time");
        }
        for (var receipt : fresh) {
            var message = receipt.gain() ? GameMessage.success(receipt.text()) : GameMessage.info(receipt.text());
            normal.pending.addLast(new Entry(message, receipt));
        }
        for (var message : messages) {
            var lane = message.level() == GameMessage.Level.WARN || message.level() == GameMessage.Level.ERROR
                ? urgent : normal;
            lane.pending.addLast(new Entry(message, null));
        }
        // No elapsed time is charged to a newly displayed message, even on a long frame.
        normal.advance(seconds);
        urgent.advance(seconds);
    }

    void clear() {
        normal.clear();
        urgent.clear();
    }
}
