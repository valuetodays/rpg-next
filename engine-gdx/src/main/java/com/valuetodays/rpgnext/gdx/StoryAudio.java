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
    private Track current;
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
        if (!available || current == next) {
            return;
        }
        try {
            if (current != null) {
                music.get(current).stop();
            }
            current = next;
            if (!muted) {
                music.get(next).play();
            }
        } catch (RuntimeException failure) {
            disable(failure);
        }
    }

    void rain(float nextVolume) {
        if (!available || rainVolume == nextVolume) {
            return;
        }
        try {
            float previous = rainVolume;
            rainVolume = nextVolume;
            if (nextVolume == 0) {
                rain.stop();
            } else {
                rain.setVolume(nextVolume);
                if (!muted && previous == 0) {
                    rain.play();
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
                    music.get(current).pause();
                }
                if (rainVolume > 0) {
                    rain.pause();
                }
            } else {
                if (current != null) {
                    music.get(current).play();
                }
                if (rainVolume > 0) {
                    rain.play();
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
        rainVolume = 0;
        if (rain != null) {
            try {
                rain.dispose();
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Rain disposal: " + failure.getMessage());
            }
            rain = null;
        }
        for (var track : music.values()) {
            try {
                track.dispose();
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Music disposal: " + failure.getMessage());
            }
        }
        music.clear();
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
