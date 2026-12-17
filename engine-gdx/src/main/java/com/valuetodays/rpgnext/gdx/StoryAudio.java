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
    private Track current;
    private Music rain;
    private float rainVolume;
    private boolean muted;
    private boolean available;

    StoryAudio() {
        try {
            // libGDX WAV Music opens its stream during construction. OpenALMusic.stop()
            // can skip reset() for tracks that never acquired a source. Memory-backed
            // sources preserve streaming/looping without leaving Windows files locked.
            for (var track : Track.values()) {
                Music asset = Gdx.audio.newMusic(new GeneratedWaveFile("music-" + track.name() + ".wav",
                    StoryWave.music(track)));
                music.put(track, asset);
                asset.setLooping(true);
                asset.setVolume(.38f);
            }
            for (var cue : Cue.values()) {
                sounds.put(cue, Gdx.audio.newSound(new GeneratedWaveFile("sound-" + cue.name() + ".wav",
                    StoryWave.effect(cue))));
            }
            rain = Gdx.audio.newMusic(new GeneratedWaveFile("ambience-rain.wav", StoryWave.rain()));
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

    void toggleMute() {
        if (!available) {
            return;
        }
        try {
            muted = !muted;
            if (muted) {
                sounds.values().forEach(Sound::stop);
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
    }
}
