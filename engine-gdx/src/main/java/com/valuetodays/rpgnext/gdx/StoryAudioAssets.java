package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentPack;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import static com.valuetodays.rpgnext.gdx.StoryAudioPlan.*;

/** Source-local, validated PCM WAV snapshots. Content validation requires no audio device. */
final class StoryAudioAssets {
    private static final int MAX_WAV = 32 * 1024 * 1024;
    private static final int MAX_SOUND = 1024 * 1024;
    private static final long MAX_TOTAL = 96L * 1024 * 1024;

    record Plan(Map<Track, String> tracks, Map<Cue, String> cues, Map<String, String> skills,
                Map<String, String> scenes, String rain, Map<String, String> music, Map<String, String> ambience) {
        Plan(Map<Track, String> tracks, Map<Cue, String> cues, Map<String, String> skills,
             Map<String, String> scenes, String rain) {
            this(tracks, cues, skills, scenes, rain, Map.of(), Map.of());
        }
        Plan {
            tracks = Map.copyOf(tracks);
            cues = Map.copyOf(cues);
            skills = Map.copyOf(skills);
            scenes = Map.copyOf(scenes);
            music = Map.copyOf(music);
            ambience = Map.copyOf(ambience);
        }

        static Plan parse(Properties properties, ContentPack content) {
            var tracks = new EnumMap<Track, String>(Track.class);
            var cues = new EnumMap<Cue, String>(Cue.class);
            var skills = new HashMap<String, String>();
            for (var track : Track.values()) {
                String path = optional(properties, "audio.track." + track.name());
                if (path != null) {
                    tracks.put(track, path);
                }
            }
            for (var cue : Cue.values()) {
                String path = optional(properties, "audio.cue." + cue.name());
                if (path != null) {
                    cues.put(cue, path);
                }
            }
            var known = new HashSet<String>();
            content.battle().heroGrowth().levels().forEach(l -> l.learn().forEach(s -> known.add(s.id())));
            content.battle().companions().forEach(c -> c.growth().levels()
                .forEach(l -> l.learn().forEach(s -> known.add(s.id()))));
            content.battle().encounters().values().forEach(e -> e.enemies()
                .forEach(a -> a.skills().forEach(s -> known.add(s.id()))));
            for (String id : known) {
                String path = optional(properties, "audio.skill." + id);
                if (path != null) {
                    skills.put(id, path);
                }
            }
            var scenes = new HashMap<String, String>();
            for (String key : properties.stringPropertyNames().stream().filter(k -> k.startsWith("audio.scene.")).sorted().toList()) {
                String id = key.substring("audio.scene.".length());
                if (!id.matches("[A-Za-z0-9_-]{1,80}") || scenes.size() >= 256) {
                    throw new IllegalArgumentException("Invalid scene sound ID: " + id);
                }
                scenes.put(id, optional(properties, key));
            }
            return new Plan(tracks, cues, skills, scenes, optional(properties, "audio.rain"),
                namedLoops(properties, "audio.music."), namedLoops(properties, "audio.ambience."));
        }

        private static Map<String, String> namedLoops(Properties p, String prefix) {
            var result = new HashMap<String, String>();
            for (String key : p.stringPropertyNames().stream().filter(k -> k.startsWith(prefix)).sorted().toList()) {
                String id = key.substring(prefix.length());
                if (!id.matches("[A-Za-z0-9_-]{1,80}") || id.equals("AUTO") || id.equals("SILENT")
                    || result.size() >= 64) {
                    throw new IllegalArgumentException("Invalid environment loop ID: " + id);
                }
                result.put(id, optional(p, key));
            }
            return result;
        }

        private static String optional(Properties p, String key) {
            Object value = p.remove(key);
            if (value == null) {
                return null;
            }
            String path = value.toString();
            if (!path.endsWith(".wav")) {
                throw new IllegalArgumentException("Expected WAV asset: " + key);
            }
            return path;
        }
    }

    private final Plan plan;
    private final Map<String, byte[]> files;

    private StoryAudioAssets(Plan plan, Map<String, byte[]> files) {
        this.plan = plan;
        this.files = Map.copyOf(files);
    }

    static StoryAudioAssets load(Plan plan, StoryContentBundle.Manifest manifest,
                                 StoryContentBundle.Source source) throws IOException {
        var soundPaths = new HashSet<>(plan.cues().values());
        soundPaths.addAll(plan.skills().values());
        soundPaths.addAll(plan.scenes().values());
        var paths = new HashSet<>(soundPaths);
        paths.addAll(plan.tracks().values());
        paths.addAll(plan.music().values());
        paths.addAll(plan.ambience().values());
        if (plan.rain() != null) {
            paths.add(plan.rain());
        }
        var files = new HashMap<String, byte[]>();
        long total = 0;
        for (String path : paths.stream().sorted().toList()) {
            TiledAtlasAssets.requireAsset(manifest, path);
            int max = soundPaths.contains(path) ? MAX_SOUND : MAX_WAV;
            byte[] bytes;
            try (var input = source.open(path)) {
                bytes = input.readNBytes(max + 1);
            }
            if (bytes.length > max) {
                throw new IOException("WAV exceeds size limit: " + path);
            }
            total += bytes.length;
            if (total > MAX_TOTAL) {
                throw new IOException("External audio budget exceeded");
            }
            validate(bytes, path);
            files.put(path, bytes);
        }
        return new StoryAudioAssets(plan, files);
    }

    /** Deliberately canonical 44-byte header: no compressed, extensible or metadata chunks. */
    static void validate(byte[] bytes, String path) throws IOException {
        if (bytes.length <= 44) {
            throw new IOException("Empty or truncated PCM WAV: " + path);
        }
        var b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int channels = Short.toUnsignedInt(b.getShort(22));
        int rate = b.getInt(24);
        int align = Short.toUnsignedInt(b.getShort(32));
        if (!tag(bytes, 0, "RIFF") || !tag(bytes, 8, "WAVE") || !tag(bytes, 12, "fmt ")
            || !tag(bytes, 36, "data") || b.getInt(4) != bytes.length - 8 || b.getInt(16) != 16
            || b.getShort(20) != 1 || channels < 1 || channels > 2 || rate < 8000 || rate > 48000
            || align != channels * 2 || b.getShort(34) != 16 || b.getInt(28) != rate * align
            || b.getInt(40) != bytes.length - 44 || (bytes.length - 44) % align != 0) {
            throw new IOException("Unsupported or malformed PCM WAV: " + path);
        }
    }

    private static boolean tag(byte[] bytes, int offset, String value) {
        for (int i = 0; i < 4; i++) {
            if (bytes[offset + i] != value.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    Plan plan() { return plan; }
    int fileCount() { return files.size(); }

    GeneratedWaveFile file(String path) {
        var bytes = files.get(path);
        if (bytes == null) {
            throw new IllegalArgumentException("Unknown external WAV: " + path);
        }
        return new GeneratedWaveFile("external.wav", bytes);
    }

    GeneratedWaveFile track(Track track) {
        String path = plan.tracks().get(track);
        return path == null ? new GeneratedWaveFile("music-" + track.name() + ".wav", StoryWave.music(track)) : file(path);
    }

    GeneratedWaveFile cue(Cue cue) {
        String path = plan.cues().get(cue);
        return path == null ? new GeneratedWaveFile("sound-" + cue.name() + ".wav", StoryWave.effect(cue)) : file(path);
    }

    GeneratedWaveFile rain() {
        return plan.rain() == null ? new GeneratedWaveFile("ambience-rain.wav", StoryWave.rain()) : file(plan.rain());
    }

    String skillPath(com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord action, Cue fallback) {
        if (fallback == null || action.outcome() != com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome.SKILL
            || action.skillId() == null) {
            return null;
        }
        return plan.skills().get(action.skillId());
    }
}
