package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import static com.valuetodays.rpgnext.gdx.StoryAudioPlan.*;

/** Presentation-owned music and effects. A failed audio backend must not end the game. */
final class StoryAudio implements AutoCloseable {
    private final Map<Track, Music> music = new EnumMap<>(Track.class);
    private final Map<Cue, Sound> sounds = new EnumMap<>(Cue.class);
    private Path directory;
    private Track current;
    private Music rain;
    private float rainVolume;
    private boolean muted;
    private boolean available;

    StoryAudio() {
        try {
            directory = Files.createTempDirectory("rpg-next-audio-");
            for (var track : Track.values()) {
                Path path = directory.resolve("music-" + track.name() + ".wav");
                Files.write(path, StoryWave.music(track));
                Music asset = Gdx.audio.newMusic(Gdx.files.absolute(path.toString()));
                music.put(track, asset);
                asset.setLooping(true);
                asset.setVolume(.38f);
            }
            for (var cue : Cue.values()) {
                Path path = directory.resolve("sound-" + cue.name() + ".wav");
                Files.write(path, StoryWave.effect(cue));
                sounds.put(cue, Gdx.audio.newSound(Gdx.files.absolute(path.toString())));
            }
            Path rainPath = directory.resolve("ambience-rain.wav");
            Files.write(rainPath, StoryWave.rain());
            rain = Gdx.audio.newMusic(Gdx.files.absolute(rainPath.toString()));
            rain.setLooping(true);
            available = true;
        } catch (IOException | RuntimeException failure) {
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
        if (directory != null) {
            try (var paths = Files.list(directory)) {
                for (var file : paths.toList()) {
                    Files.deleteIfExists(file);
                }
            } catch (IOException | RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Audio cleanup: " + failure.getMessage());
            }
            try {
                Files.deleteIfExists(directory);
            } catch (IOException | RuntimeException failure) {
                Gdx.app.log("StoryAudio", "Audio directory cleanup: " + failure.getMessage());
            }
            directory = null;
        }
    }
}
