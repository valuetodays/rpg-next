package com.valuetodays.rpgnext.gdx;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeneratedWaveFileTest {
    @Test void independentReopenableStreamsAndDefensiveCopy() throws IOException {
        byte[] source = StoryWave.music(StoryAudioPlan.Track.BATTLE);
        byte[] expected = source.clone();
        var handle = new GeneratedWaveFile("music-BATTLE.wav", source);
        source[0] = 0;
        assertEquals("wav", handle.extension());
        assertEquals(expected.length, handle.length());
        assertTrue(handle.exists());
        assertFalse(Files.exists(handle.file().toPath()));
        try (var first = handle.read(); var second = handle.read()) {
            assertInstanceOf(ByteArrayInputStream.class, first);
            assertInstanceOf(ByteArrayInputStream.class, second);
            assertNotSame(first, second);
            assertEquals('R', first.read());
            assertEquals('R', second.read());
            assertEquals('I', first.read());
            assertEquals('I', second.read());
            assertArrayEquals(java.util.Arrays.copyOfRange(expected, 2, expected.length), first.readAllBytes());
        }
        assertArrayEquals(expected, handle.readBytes());
        try (var reopened = handle.read()) {
            assertArrayEquals(expected, reopened.readAllBytes());
        }
    }

    @Test void allGeneratedTracksEffectsAndRainFitBoundedMemoryAndKeepWavBytes() {
        long size = 0;
        for (var track : StoryAudioPlan.Track.values()) {
            size += check("music-" + track.name() + ".wav", StoryWave.music(track));
        }
        for (var cue : StoryAudioPlan.Cue.values()) {
            size += check("sound-" + cue.name() + ".wav", StoryWave.effect(cue));
        }
        size += check("ambience-rain.wav", StoryWave.rain());
        assertTrue(size < 4L * 1024 * 1024, "Generated PCM exceeds the current 4 MiB budget: " + size);
    }

    private long check(String name, byte[] wav) {
        var handle = new GeneratedWaveFile(name, wav);
        assertArrayEquals(wav, handle.readBytes());
        assertEquals("RIFF", new String(wav, 0, 4, StandardCharsets.US_ASCII));
        assertEquals("WAVE", new String(wav, 8, 4, StandardCharsets.US_ASCII));
        return handle.length();
    }
}
