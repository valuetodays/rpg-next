package com.valuetodays.rpgnext.core.event;

import java.util.List;
import java.util.Objects;
import com.valuetodays.rpgnext.core.event.EventDefinition.Pose;

/** Immutable reusable scene clip; independent of rendering and wall-clock time. */
public record SceneAnimation(String id, List<Frame> frames, double frameSeconds, Mode mode, int cycles) {
    public enum Mode { ONCE, LOOP }
    public record Frame(Pose pose, int spriteFrame) {
        public Frame {
            Objects.requireNonNull(pose);
            if (spriteFrame < 0 || spriteFrame > 2) {
                throw new IllegalArgumentException("Invalid sprite frame");
            }
        }
    }

    public SceneAnimation {
        EventDefinition.requireId(id);
        frames = List.copyOf(frames);
        Objects.requireNonNull(mode);
        if (frames.isEmpty() || frames.size() > 64 || !Double.isFinite(frameSeconds)
            || frameSeconds < .02 || frameSeconds > 10 || cycles < 1 || cycles > 32
            || (mode == Mode.ONCE && cycles != 1) || frameSeconds * frames.size() * cycles > 120) {
            throw new IllegalArgumentException("Invalid scene animation: " + id);
        }
    }

    public double duration() {
        return frameSeconds * frames.size() * cycles;
    }

    public Frame frameAt(double elapsed) {
        if (!Double.isFinite(elapsed) || elapsed < 0 || elapsed > duration() + Math.ulp(duration()) * 8) {
            throw new IllegalArgumentException("Invalid animation elapsed");
        }
        int total = frames.size() * cycles;
        double index = elapsed / frameSeconds;
        int frame = (int) Math.min(total - 1, Math.floor(index + Math.ulp(index) * 8));
        return frames.get(frame % frames.size());
    }
}
