package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import java.util.EnumMap;
import java.util.Map;
import static com.valuetodays.rpgnext.gdx.StoryAudioPlan.*;

/** Presentation-owned music and effects. A failed audio backend must not end the game. */
final class StoryAudio implements AutoCloseable {
    private final Map<Track, Music> music = new EnumMap<>(Track.class);
    private final Map<Cue, Sound> sounds = new EnumMap<>(Cue.class);
    private final StoryAudioAssets assets;
    private final Map<String, Sound> skillSounds = new java.util.HashMap<>();
    private Music current;
    private final Map<String, Music> namedMusic = new java.util.HashMap<>();
    private final Map<String, Music> namedAmbience = new java.util.HashMap<>();
    private Music currentAmbience;
    private Music rain;
    private float rainVolume;
    private boolean muted;
    private boolean available;

    StoryAudio(StoryAudioAssets assets) {
        this.assets = assets;
        try {
            // libGDX WAV Music opens its stream during construction. OpenALMusic.stop()
            // can skip reset() for tracks that never acquired a source. Memory-backed
            // sources preserve streaming/looping without leaving Windows files locked.
            for (var track : Track.values()) {
                Music asset = Gdx.audio.newMusic(assets.track(track));
                music.put(track, asset);
                asset.setLooping(true);
                asset.setVolume(.38f);
            }
            for (var cue : Cue.values()) {
                sounds.put(cue, Gdx.audio.newSound(assets.cue(cue)));
            }
            var customPaths = new java.util.HashSet<>(assets.plan().skills().values());
            customPaths.addAll(assets.plan().scenes().values());
            for (String path : customPaths) {
                skillSounds.put(path, Gdx.audio.newSound(assets.file(path)));
            }
            var musicByPath = new java.util.HashMap<String, Music>();
            for (var entry : assets.plan().music().entrySet()) {
                Music asset = musicByPath.computeIfAbsent(entry.getValue(), path -> Gdx.audio.newMusic(assets.file(path)));
                namedMusic.put(entry.getKey(), asset);
                asset.setLooping(true);
                asset.setVolume(.38f);
            }
            // The layers use distinct playback objects, even when they share the same WAV.
            var ambienceByPath = new java.util.HashMap<String, Music>();
            for (var entry : assets.plan().ambience().entrySet()) {
                Music asset = ambienceByPath.computeIfAbsent(entry.getValue(), path -> Gdx.audio.newMusic(assets.file(path)));
                namedAmbience.put(entry.getKey(), asset);
                asset.setLooping(true);
            }
            rain = Gdx.audio.newMusic(assets.rain());
            rain.setLooping(true);
            available = true;
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    String smokeStatus() {
        // Backend/asset status, not evidence of audible playback.
        return (available ? "ASSETS_READY" : "UNAVAILABLE") + ":" + Gdx.audio.getClass().getSimpleName();
    }

    String label() {
        return !available ? "音频不可用" : muted ? "静音" : "声音开启";
    }

    void track(Track next) {
        track(next, "AUTO");
    }

    void track(Track fallback, String id) {
        if (!available) {
            return;
        }
        Music next = switch (id) {
            case "AUTO" -> music.get(fallback);
            case "SILENT" -> null;
            default -> namedMusic.get(id);
        };
        if (current == next) {
            return;
        }
        try {
            if (current != null) {
                current.stop();
            }
            current = next;
            if (current != null && !muted) {
                current.play();
            }
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    void rain(float nextVolume) {
        ambience("AUTO", nextVolume);
    }

    void ambience(String id, float nextVolume) {
        if (!available) {
            return;
        }
        Music next = nextVolume == 0 ? null : switch (id) {
            case "AUTO" -> rain;
            case "SILENT" -> null;
            default -> namedAmbience.get(id);
        };
        if (currentAmbience == next && rainVolume == nextVolume) {
            return;
        }
        try {
            boolean changed = currentAmbience != next;
            if (changed && currentAmbience != null) {
                currentAmbience.stop();
            }
            currentAmbience = next;
            rainVolume = nextVolume;
            if (next != null) {
                next.setVolume(nextVolume);
                if (!muted && changed) {
                    next.play();
                }
            }
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    void cue(Cue cue) {
        if (!available || muted || cue == null) {
            return;
        }
        try {
            sounds.get(cue).play(.55f);
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    void impact(com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord action, Cue fallback) {
        if (!available || muted || fallback == null) {
            return;
        }
        String path = assets.skillPath(action, fallback);
        if (path == null) {
            cue(fallback);
            return;
        }
        try {
            skillSounds.get(path).play(.55f);
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    void scene(String id) {
        if (!available || muted) {
            return;
        }
        String path = assets.plan().scenes().get(id);
        if (path == null) {
            return;
        }
        try {
            skillSounds.get(path).play(.55f);
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    void toggleMute() {
        if (!available) {
            return;
        }
        try {
            muted = !muted;
            if (muted) {
                sounds.values().forEach(Sound::stop);
                skillSounds.values().forEach(Sound::stop);
                if (current != null) {
                    current.pause();
                }
                if (currentAmbience != null) {
                    currentAmbience.pause();
                }
            } else {
                if (current != null) {
                    current.play();
                }
                if (currentAmbience != null) {
                    currentAmbience.play();
                }
            }
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    private void disable(Exception failure) {
        Gdx.app.log("StoryAudio", "Audio disabled: " + failure.getMessage());
        close();
    }

    @Override public void close() {
        available = false;
        current = null;
        currentAmbience = null;
        rainVolume = 0;
        if (rain != null) {
            try {
                rain.dispose();
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Rain disposal: " + failure.getMessage());
            }
            rain = null;
        }
        var loops = new java.util.HashSet<>(music.values());
        loops.addAll(namedMusic.values());
        loops.addAll(namedAmbience.values());
        for (var track : loops) {
            try {
                track.dispose();
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Music disposal: " + failure.getMessage());
            }
        }
        music.clear();
        namedMusic.clear();
        namedAmbience.clear();
        for (var cue : sounds.values()) {
            try {
                cue.dispose();
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Sound disposal: " + failure.getMessage());
            }
        }
        sounds.clear();
        for (var sound : skillSounds.values()) {
            try {
                sound.dispose();
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Skill sound disposal: " + failure.getMessage());
            }
        }
        skillSounds.clear();
    }
}
