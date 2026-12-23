package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import java.util.ArrayDeque;
import java.util.List;

/** Presentation-only FIFO: show each new receipt once, without blocking gameplay. */
final class ResourceFeedbackPlayback {
    static final double DURATION_SECONDS = 1.8;
    private final ArrayDeque<ResourceFeedback> pending = new ArrayDeque<>();
    private ResourceFeedback current;
    private double remaining;

    ResourceFeedback current() {
        return current;
    }

    void advance(double seconds, List<ResourceFeedback> fresh) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid feedback elapsed time");
        }
        if (current != null) {
            remaining = Math.max(0, remaining - seconds);
            if (remaining <= 1e-9) {
                current = null;
            }
        }
        pending.addAll(fresh);
        // Do not consume time from a newly displayed receipt, even on a long frame.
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
