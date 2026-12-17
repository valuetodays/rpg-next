package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static com.valuetodays.rpgnext.gdx.StoryAudioPlan.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryAudioAssetsTest {
    @TempDir Path directory;
    private static final String CONFIG = """
        audio.track.BATTLE=audio/music.wav
        audio.rain=audio/music.wav
        audio.cue.HIT=audio/hit.wav
        audio.skill.slash=audio/slash.wav
        """;

    private static ActionRecord skill(Outcome outcome) {
        return new ActionRecord(1, "player", "enemy", outcome, 1, "damage", List.of(),
            "slash", SkillDefinition.Effect.DAMAGE, List.of());
    }

    @Test void externalAudioUsesExactSourceBytesAndOptionalDefaults() throws Exception {
        Path root = directory.resolve("外置 audio");
        StoryContentBundle.exportBundled(root);
        var original = StoryContentBundle.load(root);
        assertEquals(0, original.audioAssets().fileCount());
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).stripTrailing()
            + ",audio/music.wav,audio/hit.wav,audio/slash.wav\n");
        Path art = root.resolve(original.manifest().art());
        Files.writeString(art, Files.readString(art) + "\n" + CONFIG);
        Files.createDirectories(root.resolve("audio"));
        byte[] music = StoryWave.music(Track.TITLE);
        byte[] hit = StoryWave.effect(Cue.CONFIRM);
        byte[] slash = StoryWave.effect(Cue.GUARD);
        Files.write(root.resolve("audio/music.wav"), music);
        Files.write(root.resolve("audio/hit.wav"), hit);
        Files.write(root.resolve("audio/slash.wav"), slash);

        var changed = StoryContentBundle.load(root);
        var assets = changed.audioAssets();
        assertEquals(3, assets.fileCount());
        assertEquals(original.base().battle(), changed.base().battle());
        assertArrayEquals(music, assets.track(Track.BATTLE).readBytes());
        assertArrayEquals(music, assets.rain().readBytes());
        assertArrayEquals(hit, assets.cue(Cue.HIT).readBytes());
        assertArrayEquals(StoryWave.music(Track.VILLAGE), assets.track(Track.VILLAGE).readBytes());
        assertArrayEquals(StoryWave.effect(Cue.HEAL), assets.cue(Cue.HEAL).readBytes());
        String custom = assets.skillPath(skill(Outcome.SKILL), Cue.SKILL);
        assertEquals("audio/slash.wav", custom);
        assertArrayEquals(slash, assets.file(custom).readBytes());
        assertNull(assets.skillPath(skill(Outcome.SKILL), null));
        assertNull(assets.skillPath(skill(Outcome.SKIPPED), Cue.SKILL));
        assertEquals(0, StoryContentBundle.load((Path) null).audioAssets().fileCount());

        // The loaded snapshot owns memory, not filesystem handles. Changing the file does not
        // mutate previously loaded bytes, and independent streams reopen at the start.
        Files.delete(root.resolve("audio/music.wav"));
        var handle = assets.track(Track.BATTLE);
        try (var stream = handle.read(); var second = handle.read()) {
            assertInstanceOf(ByteArrayInputStream.class, stream);
            assertEquals('R', stream.read());
            assertArrayEquals(music, second.readAllBytes());
        }
        assertArrayEquals(music, handle.readBytes());
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }

    @Test void invalidAudioBindingsAndPcmAreRejectedBeforeBackendStartup() throws Exception {
        Path root = directory.resolve("invalid");
        StoryContentBundle.exportBundled(root);
        var bundle = StoryContentBundle.load(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        String originalManifest = Files.readString(manifest);
        String withAssets = originalManifest.stripTrailing() + ",audio/music.wav,audio/hit.wav,audio/slash.wav\n";
        Files.writeString(manifest, withAssets);
        Path art = root.resolve(bundle.manifest().art());
        String originalArt = Files.readString(art);
        Files.createDirectories(root.resolve("audio"));
        byte[] wav = StoryWave.effect(Cue.GUARD);
        for (String name : List.of("music.wav", "hit.wav", "slash.wav")) {
            Files.write(root.resolve("audio").resolve(name), wav);
        }
        for (String bad : List.of(CONFIG.replace("audio.track.BATTLE", "audio.track.UNKNOWN"),
            CONFIG.replace("audio.skill.slash", "audio.skill.unknown"),
            CONFIG.replace("audio.cue.HIT", "audio.cue.UNKNOWN"),
            CONFIG.replace("audio/hit.wav", "audio/hit.mp3"),
            CONFIG.replace("audio/hit.wav", "../hit.wav"),
            CONFIG + "audio.cue.HIT=audio/slash.wav\n")) {
            assertNotEquals(CONFIG, bad);
            Files.writeString(art, originalArt + "\n" + bad);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(art, originalArt + "\n" + CONFIG);
        Files.writeString(manifest, originalManifest);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(manifest, withAssets);
        Path sound = root.resolve("audio/hit.wav");
        byte[] bad = wav.clone();
        ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putShort(34, (short) 8);
        Files.write(sound, bad);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.write(sound, java.util.Arrays.copyOf(wav, wav.length - 1));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.write(sound, new byte[1024 * 1024 + 1]);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.write(sound, wav);
        assertEquals(3, StoryContentBundle.load(root).audioAssets().fileCount());
    }

    @Test void canonicalPcmValidatesStereoAndRejectsHeaderMismatches() throws Exception {
        byte[] mono = StoryWave.effect(Cue.HIT);
        StoryAudioAssets.validate(mono, "mono.wav");
        byte[] stereo = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN)
            .put(new byte[]{'R','I','F','F'}).putInt(40)
            .put(new byte[]{'W','A','V','E','f','m','t',' '}).putInt(16)
            .putShort((short) 1).putShort((short) 2).putInt(44100).putInt(176400)
            .putShort((short) 4).putShort((short) 16)
            .put(new byte[]{'d','a','t','a'}).putInt(4).putInt(0).array();
        StoryAudioAssets.validate(stereo, "stereo.wav");
        for (int offset : new int[]{4, 16, 24, 28, 40}) {
            byte[] bad = stereo.clone();
            ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putInt(offset, 0);
            assertThrows(IOException.class, () -> StoryAudioAssets.validate(bad, "bad.wav"));
        }
    }
}
