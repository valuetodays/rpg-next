package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.content.SceneEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Presentation-only player. Completion is the only signal to the existing newGame entry point. */
final class OpeningCinematic {
    record Frame(String shot, String mapId, long mapVisit, float heroX, float heroY, Direction facing,
                 boolean walking, float walkProgress, float cameraX, float cameraY,
                 float shadowX, float shadowY, float shadowAlpha, float lightningAlpha,
                 float fadeAlpha, float rainVolume, String subtitle, boolean titleCard, boolean outdoors,
                 SceneEnvironment.Weather weather, SceneEnvironment.Light light, StoryAudioPlan.Track music) {
        Frame {
            if (shot == null || facing == null || subtitle == null || titleCard != (mapId == null)) {
                throw new IllegalArgumentException("Opening frame is incomplete");
            }
            for (float value : new float[]{heroX, heroY, walkProgress, cameraX, cameraY, shadowX, shadowY,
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

        boolean heroVisible() { return !titleCard; }
    }

    record Update(List<StoryAudioPlan.Cue> cues, boolean completed) {
        Update {
            cues = List.copyOf(cues);
        }
    }

    private final OpeningPlan plan;
    private final double totalSeconds;
    private double elapsed;
    private boolean completed;

    OpeningCinematic(OpeningPlan plan) {
        this.plan = Objects.requireNonNull(plan);
        this.totalSeconds = plan.totalSeconds();
    }

    Update advance(double deltaSeconds, boolean skip) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException("Invalid opening elapsed time");
        }
        if (completed) {
            return new Update(List.of(), true);
        }
        if (skip) {
            elapsed = totalSeconds;
            completed = true;
            return new Update(List.of(), true);
        }
        double previous = elapsed;
        elapsed = Math.min(totalSeconds, elapsed + deltaSeconds);
        var cues = new ArrayList<StoryAudioPlan.Cue>();
        double start = 0;
        for (var shot : plan.shots()) {
            if (shot.sound() != null) {
                double at = start + shot.sound().at();
                if (previous < at && elapsed >= at) {
                    cues.add(shot.sound().cue());
                }
            }
            start += shot.seconds();
        }
        completed = elapsed >= totalSeconds;
        return new Update(cues, completed);
    }

    Frame frame() {
        double start = 0;
        long visit = 0;
        String previousMap = null;
        for (var shot : plan.shots()) {
            if (!Objects.equals(previousMap, shot.map()) || shot.cameraCut()) {
                visit++;
            }
            previousMap = shot.map();
            if (elapsed < start + shot.seconds() || shot == plan.shots().getLast()) {
                return sample(shot, visit, (float) Math.max(0, Math.min(1, (elapsed - start) / shot.seconds())));
            }
            start += shot.seconds();
        }
        throw new IllegalStateException("Opening has no shot");
    }

    private static Frame sample(OpeningPlan.Shot shot, long visit, float p) {
        if (shot.card()) {
            return new Frame(shot.id(), null, visit, 0, 0, Direction.DOWN, false, 0,
                0, 0, 0, 0, 0, 0, 0, 0, shot.subtitle(), true, false,
                shot.weather(), shot.light(), shot.music());
        }
        int size = shot.tileSize();
        float shadowX = 0, shadowY = 0, shadowAlpha = 0;
        if (shot.shadow() != null) {
            var s = shot.shadow();
            float travel = ramp(p, s.enterStart(), s.exitEnd());
            shadowX = s.motion().xAt(travel) * size;
            shadowY = s.motion().yAt(travel) * size;
            shadowAlpha = ramp(p, s.enterStart(), s.enterEnd()) * (1 - ramp(p, s.exitStart(), s.exitEnd())) * s.peak();
        }
        float flash = 0;
        for (var pulse : shot.flashes()) {
            flash = Math.max(flash, pulse(p, pulse.start(), pulse.duration(), pulse.peak()));
        }
        float fade = 0;
        if (shot.fadeIn() > 0 && p < shot.fadeIn()) {
            fade = 1 - p / shot.fadeIn();
        } else if (shot.fadeOut() > 0 && p > 1 - shot.fadeOut()) {
            fade = Math.min(1, (p - (1 - shot.fadeOut())) / shot.fadeOut());
        }
        // Opening motion is authored in tiles. Reuse the normal one-cycle-per-tile gait,
        // rather than stretching one cycle over an entire multi-tile shot.
        double distance = Math.hypot(shot.hero().dx(), shot.hero().dy());
        boolean walking = shot.walking() && distance > 0;
        double traveled = distance * p;
        float walkProgress = walking ? (float) (traveled - Math.floor(traveled)) : 0;
        return new Frame(shot.id(), shot.map(), visit,
            shot.hero().xAt(p) * size, shot.hero().yAt(p) * size, shot.facing(),
            walking, walkProgress, shot.camera().xAt(p) * size, shot.camera().yAt(p) * size,
            shadowX, shadowY, shadowAlpha, flash, fade, shot.rain() * (1 - shot.rainDrop() * p),
            shot.subtitle(), false, shot.outdoors(), shot.weather(), shot.light(), shot.music());
    }

    boolean completed() { return completed; }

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
