package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.content.SceneEnvironment;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Validated, presentation-only opening timeline. No event or gameplay state. */
record OpeningPlan(List<Shot> shots) {
    record Motion(float x, float y, float dx, float dy) {
        float xAt(float p) { return x + dx * p; }
        float yAt(float p) { return y + dy * p; }
    }
    record Shadow(Motion motion, float enterStart, float enterEnd,
                  float exitStart, float exitEnd, float peak) {}
    record Pulse(float start, float duration, float peak) {}
    record Sound(StoryAudioPlan.Cue cue, double at) {}
    record Shot(String id, double seconds, String map, int tileSize, Motion hero, Direction facing,
                boolean walking, Motion camera, boolean cameraCut,
                SceneEnvironment.Weather weather, SceneEnvironment.Light light, boolean outdoors,
                float rain, float rainDrop, float fadeIn, float fadeOut, Shadow shadow,
                List<Pulse> flashes, Sound sound, StoryAudioPlan.Track music, String subtitle) {
        Shot {
            flashes = List.copyOf(flashes);
        }
        boolean card() { return map == null; }
    }

    OpeningPlan {
        shots = List.copyOf(shots);
        if (shots.isEmpty() || !shots.getLast().card()) {
            throw new IllegalArgumentException("Opening requires a final title card");
        }
    }

    double totalSeconds() {
        double total = 0;
        for (Shot shot : shots) {
            total += shot.seconds();
        }
        return total;
    }

    static OpeningPlan load(String path, StoryContentBundle.Source source, ChapterOneTiledMaps maps) throws IOException {
        Function<String, TileMap> grid = id -> maps.map(id).collision().grid();
        if (path == null) {
            // Compatibility for manifests predating the explicit opening key, not a missing-file fallback.
            return read(new StringReader(LEGACY), grid);
        }
        try (var reader = new InputStreamReader(source.open(path), StandardCharsets.UTF_8)) {
            return read(reader, grid);
        }
    }

    static OpeningPlan read(Reader source, Function<String, TileMap> grid) throws IOException {
        var values = new LinkedHashMap<String, String>();
        var reader = new BufferedReader(source);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank() || line.stripLeading().startsWith("#")) {
                continue;
            }
            int separator = line.indexOf('=');
            if (separator < 1) {
                throw new IllegalArgumentException("Expected opening key=value");
            }
            String key = line.substring(0, separator).strip();
            String value = line.substring(separator + 1).strip();
            if (!key.matches("[A-Za-z0-9_.-]+") || value.isEmpty() || values.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Invalid or duplicate opening key: " + key);
            }
        }
        if (!"1".equals(take(values, "format"))) {
            throw new IllegalArgumentException("Unsupported opening format");
        }
        String[] ids = take(values, "shots").split(",", -1);
        if (ids.length > 64 || java.util.Set.copyOf(List.of(ids)).size() != ids.length) {
            throw new IllegalArgumentException("Invalid opening shot list");
        }
        var shots = new ArrayList<Shot>();
        for (String id : ids) {
            if (!id.matches("[A-Za-z0-9_-]{1,80}")) {
                throw new IllegalArgumentException("Invalid opening shot ID: " + id);
            }
            String key = "shot." + id + ".";
            double seconds = Double.parseDouble(take(values, key + "seconds"));
            if (!Double.isFinite(seconds) || seconds < .1 || seconds > 120) {
                throw new IllegalArgumentException("Invalid opening duration: " + id);
            }
            var music = StoryAudioPlan.Track.valueOf(take(values, key + "music"));
            String subtitle = take(values, key + "subtitle");
            if (subtitle.length() > 160) {
                throw new IllegalArgumentException("Opening subtitle is too long: " + id);
            }
            Sound sound = null;
            String soundValue = values.remove(key + "sound");
            if (soundValue != null) {
                String[] parts = soundValue.split(",", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Invalid opening sound: " + id);
                }
                double at = Double.parseDouble(parts[1]);
                if (!Double.isFinite(at) || at <= 0 || at > seconds) {
                    throw new IllegalArgumentException("Opening sound offset out of range: " + id);
                }
                sound = new Sound(StoryAudioPlan.Cue.valueOf(parts[0]), at);
            }
            String map = values.remove(key + "map");
            if (map == null) {
                shots.add(new Shot(id, seconds, null, 0, null, Direction.DOWN, false, null, false,
                    SceneEnvironment.Weather.CLEAR, SceneEnvironment.Light.DAY, false,
                    0, 0, 0, 0, null, List.of(), sound, music, subtitle));
                continue;
            }
            TileMap tile = grid.apply(map);
            if (tile == null) {
                throw new IllegalArgumentException("Unknown opening map: " + map);
            }
            Motion hero = motion(take(values, key + "hero"), tile);
            String cameraValue = values.remove(key + "camera");
            Motion camera = cameraValue == null ? hero : motion(cameraValue, tile);
            boolean cut = bool(values.getOrDefault(key + "cameraCut", "false"));
            values.remove(key + "cameraCut");
            Direction facing = Direction.valueOf(take(values, key + "facing"));
            boolean walking = bool(take(values, key + "walking"));
            var weather = SceneEnvironment.Weather.valueOf(take(values, key + "weather"));
            var light = SceneEnvironment.Light.valueOf(take(values, key + "light"));
            boolean outdoors = bool(take(values, key + "outdoors"));
            float[] rain = numbers(take(values, key + "rain"), 2);
            range(rain[0], 0, .48f);
            range(rain[1], 0, 1);
            String fadeValue = values.remove(key + "fade");
            float[] fade = fadeValue == null ? new float[2] : numbers(fadeValue, 2);
            range(fade[0], 0, 1);
            range(fade[1], 0, 1);
            if (fade[0] + fade[1] > 1) {
                throw new IllegalArgumentException("Overlapping opening fades: " + id);
            }
            Shadow shadow = null;
            String shadowValue = values.remove(key + "shadow");
            if (shadowValue != null) {
                float[] s = numbers(shadowValue, 7);
                point(s[0], s[1], tile);
                for (int i = 2; i < 7; i++) {
                    range(s[i], 0, 1);
                }
                if (!(s[2] < s[3] && s[3] <= s[4] && s[4] < s[5])) {
                    throw new IllegalArgumentException("Invalid opening shadow timing: " + id);
                }
                String offset = values.remove(key + "shadowOffset");
                float[] delta = offset == null ? new float[]{0, 0} : numbers(offset, 2);
                point(s[0] + delta[0], s[1] + delta[1], tile);
                shadow = new Shadow(new Motion(s[0], s[1], delta[0], delta[1]), s[2], s[3], s[4], s[5], s[6]);
            }
            var flashes = new ArrayList<Pulse>();
            String flashValue = values.remove(key + "flashes");
            if (flashValue != null) {
                for (String pulse : flashValue.split(";", -1)) {
                    float[] p = numbers(pulse, 3);
                    range(p[0], 0, 1);
                    range(p[1], .001f, 1);
                    range(p[2], 0, 1);
                    if (p[0] + p[1] > 1 || flashes.size() >= 16) {
                        throw new IllegalArgumentException("Invalid opening flash timing: " + id);
                    }
                    flashes.add(new Pulse(p[0], p[1], p[2]));
                }
            }
            shots.add(new Shot(id, seconds, map, tile.tileSize(), hero, facing, walking, camera, cut,
                weather, light, outdoors, rain[0], rain[1], fade[0], fade[1], shadow,
                flashes, sound, music, subtitle));
        }
        if (!values.isEmpty()) {
            throw new IllegalArgumentException("Unknown opening keys: " + values.keySet());
        }
        var plan = new OpeningPlan(shots);
        if (plan.totalSeconds() > 600) {
            throw new IllegalArgumentException("Opening exceeds 600 seconds");
        }
        return plan;
    }

    private static String take(Map<String, String> values, String key) {
        String value = values.remove(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing opening key: " + key);
        }
        return value;
    }

    private static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid opening boolean: " + value);
        };
    }

    private static float[] numbers(String value, int length) {
        String[] parts = value.split(",", -1);
        if (parts.length != length) {
            throw new IllegalArgumentException("Invalid opening numeric tuple: " + value);
        }
        float[] result = new float[length];
        for (int i = 0; i < length; i++) {
            result[i] = Float.parseFloat(parts[i]);
            if (!Float.isFinite(result[i])) {
                throw new IllegalArgumentException("Non-finite opening value: " + value);
            }
        }
        return result;
    }

    private static Motion motion(String value, TileMap tile) {
        float[] p = numbers(value, 4);
        point(p[0], p[1], tile);
        point(p[0] + p[2], p[1] + p[3], tile);
        return new Motion(p[0], p[1], p[2], p[3]);
    }

    private static void point(float x, float y, TileMap tile) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || x < 0 || y < 0
            || x >= tile.columns() || y >= tile.rows()) {
            throw new IllegalArgumentException("Opening coordinate outside map");
        }
    }

    private static void range(float value, float min, float max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException("Opening value outside range");
        }
    }

    private static final String LEGACY = """
        # E02.05 — opening presentation, tile coordinates with bottom-left origin.
        format=1
        shots=rainy_approach,lightning_shadow,inn_entry,morning_card
        
        shot.rainy_approach.seconds=4.2
        shot.rainy_approach.map=M01
        shot.rainy_approach.hero=39.5,20.5,-5.5,0
        shot.rainy_approach.facing=LEFT
        shot.rainy_approach.walking=true
        shot.rainy_approach.weather=RAIN
        shot.rainy_approach.light=NIGHT
        shot.rainy_approach.outdoors=true
        shot.rainy_approach.rain=0.48,0
        shot.rainy_approach.music=TRAIL
        shot.rainy_approach.subtitle=雨势渐急，沈舟沿着村道赶路。
        
        shot.lightning_shadow.seconds=2.3
        shot.lightning_shadow.map=M01
        shot.lightning_shadow.hero=34,20.5,0,0
        shot.lightning_shadow.facing=LEFT
        shot.lightning_shadow.walking=false
        shot.lightning_shadow.weather=RAIN
        shot.lightning_shadow.light=NIGHT
        shot.lightning_shadow.outdoors=true
        shot.lightning_shadow.rain=0.48,0
        shot.lightning_shadow.shadow=38.5,23.5,0.12,0.25,0.78,0.94,0.92
        shot.lightning_shadow.flashes=0.10,0.24,0.94;0.72,0.13,0.52
        shot.lightning_shadow.sound=THUNDER,0.25
        shot.lightning_shadow.music=TRAIL
        shot.lightning_shadow.subtitle=一道闪电划过，远处屋檐下掠过一道黑影。
        
        shot.inn_entry.seconds=3.2
        shot.inn_entry.map=M02
        shot.inn_entry.hero=10.5,1.5,0,1.8
        shot.inn_entry.facing=UP
        shot.inn_entry.walking=true
        shot.inn_entry.weather=RAIN
        shot.inn_entry.light=NIGHT
        shot.inn_entry.outdoors=false
        shot.inn_entry.rain=0.168,0.8
        shot.inn_entry.fade=0.12,0.14
        shot.inn_entry.music=TRAIL
        shot.inn_entry.subtitle=沈舟推开临溪客栈的门，身后的雨声渐远。
        
        shot.morning_card.seconds=2.3
        shot.morning_card.music=TRAIL
        shot.morning_card.subtitle=次日清晨
        """;
}
