package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;

/**
 * Presentation-only new-game prelude. It never creates or mutates a GameSession.
 * Completion is the only signal that lets StoryGame call its existing newGame entry point.
 */
final class OpeningCinematic {
    enum Shot { RAINY_APPROACH, LIGHTNING_SHADOW, INN_ENTRY, MORNING_CARD }

    record Frame(Shot shot, String mapId, float heroX, float heroY, Direction facing,
                 boolean walking, float walkProgress, float shadowX, float shadowY,
                 float shadowAlpha, float lightningAlpha, float fadeAlpha, float rainVolume,
                 String subtitle, boolean titleCard, boolean outdoors) {
        Frame {
            if (shot == null || facing == null || subtitle == null) {
                throw new IllegalArgumentException("Opening frame is incomplete");
            }
            if (titleCard != (mapId == null) || titleCard != (shot == Shot.MORNING_CARD)) {
                throw new IllegalArgumentException("Opening title-card frame is inconsistent");
            }
            for (float value : new float[]{heroX, heroY, walkProgress, shadowX, shadowY,
                shadowAlpha, lightningAlpha, fadeAlpha, rainVolume}) {
                if (!Float.isFinite(value)) {
                    throw new IllegalArgumentException("Opening frame contains a non-finite value");
                }
            }
            if (walkProgress < 0 || walkProgress > 1 || shadowAlpha < 0 || shadowAlpha > 1
                || lightningAlpha < 0 || lightningAlpha > 1 || fadeAlpha < 0 || fadeAlpha > 1
                || rainVolume < 0 || rainVolume > .48f) {
                throw new IllegalArgumentException("Opening frame value is outside its range");
            }
        }

        boolean heroVisible() {
            return !titleCard;
        }
    }

    record Update(boolean thunder, boolean completed) {}

    static final double RAINY_APPROACH_SECONDS = 4.2;
    static final double LIGHTNING_SHADOW_SECONDS = 2.3;
    static final double INN_ENTRY_SECONDS = 3.2;
    static final double MORNING_CARD_SECONDS = 2.3;
    static final double TOTAL_SECONDS = RAINY_APPROACH_SECONDS + LIGHTNING_SHADOW_SECONDS
        + INN_ENTRY_SECONDS + MORNING_CARD_SECONDS;
    static final double THUNDER_AT_SECONDS = RAINY_APPROACH_SECONDS + .25;

    private double elapsed;
    private boolean completed;
    private boolean thunderPlayed;

    Update advance(double deltaSeconds, boolean skip) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException("Invalid opening elapsed time");
        }
        if (completed) {
            return new Update(false, true);
        }
        if (skip) {
            elapsed = TOTAL_SECONDS;
            completed = true;
            return new Update(false, true);
        }

        double previous = elapsed;
        elapsed = Math.min(TOTAL_SECONDS, elapsed + deltaSeconds);
        boolean thunder = !thunderPlayed && previous < THUNDER_AT_SECONDS && elapsed >= THUNDER_AT_SECONDS;
        if (thunder) {
            thunderPlayed = true;
        }
        if (elapsed >= TOTAL_SECONDS) {
            completed = true;
        }
        return new Update(thunder, completed);
    }

    Frame frame() {
        if (elapsed < RAINY_APPROACH_SECONDS) {
            float progress = progress(elapsed, 0, RAINY_APPROACH_SECONDS);
            return new Frame(Shot.RAINY_APPROACH, "M01",
                (39.5f - 5.5f * progress) * 32f, 20.5f * 32f, Direction.LEFT,
                true, progress, 0, 0, 0, 0, 0, .48f,
                "雨势渐急，沈舟沿着村道赶路。", false, true);
        }
        if (elapsed < RAINY_APPROACH_SECONDS + LIGHTNING_SHADOW_SECONDS) {
            double start = RAINY_APPROACH_SECONDS;
            float progress = progress(elapsed, start, LIGHTNING_SHADOW_SECONDS);
            float shadow = ramp(progress, .12f, .25f) * (1 - ramp(progress, .78f, .94f)) * .92f;
            float flash = Math.max(pulse(progress, .10f, .24f, .94f),
                pulse(progress, .72f, .13f, .52f));
            return new Frame(Shot.LIGHTNING_SHADOW, "M01", 34f * 32f, 20.5f * 32f,
                Direction.LEFT, false, 0, 38.5f * 32f, 23.5f * 32f,
                shadow, flash, 0, .48f,
                "一道闪电划过，远处屋檐下掠过一道黑影。", false, true);
        }
        double innStart = RAINY_APPROACH_SECONDS + LIGHTNING_SHADOW_SECONDS;
        if (elapsed < innStart + INN_ENTRY_SECONDS) {
            float progress = progress(elapsed, innStart, INN_ENTRY_SECONDS);
            float fade = progress < .12f ? 1 - progress / .12f
                : progress > .86f ? (progress - .86f) / .14f : 0;
            return new Frame(Shot.INN_ENTRY, "M02", 10.5f * 32f,
                (1.5f + 1.8f * progress) * 32f, Direction.UP,
                true, progress, 0, 0, 0, 0, fade, .168f * (1 - .8f * progress),
                "沈舟推开临溪客栈的门，身后的雨声渐远。", false, false);
        }
        return new Frame(Shot.MORNING_CARD, null, 0, 0, Direction.DOWN,
            false, 0, 0, 0, 0, 0, 0, 0,
            "次日清晨", true, false);
    }

    boolean completed() {
        return completed;
    }

    private static float progress(double elapsed, double start, double duration) {
        return (float) Math.max(0, Math.min(1, (elapsed - start) / duration));
    }

    private static float ramp(float value, float start, float end) {
        float normalized = Math.max(0, Math.min(1, (value - start) / (end - start)));
        return normalized * normalized * (3 - 2 * normalized);
    }

    private static float pulse(float value, float start, float duration, float peak) {
        float normalized = (value - start) / duration;
        if (normalized < 0 || normalized > 1) {
            return 0;
        }
        return (float) Math.sin(Math.PI * normalized) * peak;
    }
}
