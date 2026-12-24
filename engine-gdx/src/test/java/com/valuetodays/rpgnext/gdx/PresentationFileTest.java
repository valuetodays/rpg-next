package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.event.EventDefinition.PlaySound;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PresentationFileTest {
    @TempDir Path directory;
    private static final String LEGACY = """
        battleEffects=flash
        battleEffect.flash.image=effects/flash.png
        battleEffect.flash.size=16,16
        battleEffect.flash.strip=0,0,16,16,1
        battleEffect.flash.drawSize=32,32
        battleSkill.slash.windupMs=200
        battleSkill.slash.travelMs=300
        battleSkill.slash.recoveryMs=400
        battleSkill.slash.motion=STATIONARY
        battleSkill.slash.cue=DEFAULT
        battleSkill.slash.impactEffect=flash
        audio.scene.door=audio/door.wav
        audio.skill.slash=audio/door.wav
        audio.music.night=audio/door.wav
        audio.ambience.wind=audio/door.wav
        """;
    private static final String JSON = """
        {
          "format": 1,
          "effects": {
            "flash": {"image":"effects/flash.png","size":[16,16],"strip":[0,0,16,16,1],"drawSize":[32,32]}
          },
          "skills": {
            "slash": {"windupMs":200,"travelMs":300,"recoveryMs":400,
                      "motion":"STATIONARY","cue":"DEFAULT","impactEffect":"flash"}
          },
          "audio": {
            "scenes":{"door":"audio/door.wav"},
            "skills":{"slash":"audio/door.wav"},
            "music":{"night":"audio/door.wav"},
            "ambience":{"wind":"audio/door.wav"}
          }
        }
        """;

    @Test void independentPresentationMatchesLegacyAndValidatesSceneReferences() throws Exception {
        Path root = directory.resolve("presentation");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        String originalManifest = Files.readString(manifest).stripTrailing()
            + ",effects/flash.png,audio/door.wav\n";
        Files.writeString(manifest, originalManifest);
        Path art = root.resolve(before.manifest().art());
        String originalArt = Files.readString(art);
        Files.createDirectories(root.resolve("effects"));
        var png = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        png.setRGB(1, 1, 0x80FFFFFF);
        assertTrue(ImageIO.write(png, "png", root.resolve("effects/flash.png").toFile()));
        Files.createDirectories(root.resolve("audio"));
        byte[] wav = StoryWave.effect(StoryAudioPlan.Cue.HIT);
        Files.write(root.resolve("audio/door.wav"), wav);
        Path chapter = root.resolve(before.manifest().chapter());
        String prefix = "map.M01.event.enter_inn.";
        String originalChapter = Files.readString(chapter).replace("\r\n", "\n");
        // This fixture intentionally authors a legacy multi-action event, not a directed door.
        // Keep the production single-action contract strict and isolate the presentation test here.
        String directed = prefix + "action.1.arrivalFacing=UP\n";
        assertTrue(originalChapter.contains(directed));
        String scene = originalChapter.replace(directed, "")
            .replace(prefix + "actions=1", prefix + "actions=2")
            .replace(prefix + "action.1.", prefix + "action.2.")
            .replace(prefix + "lock=PARTICIPANTS", prefix + "lock=ALL")
            + "\n" + prefix + "action.1.type=PLAY_SOUND\n" + prefix + "action.1.sound=door\n";
        Files.writeString(chapter, scene);
        var missingSound = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(missingSound.getMessage().contains("Unknown scene sound: door"), missingSound.getMessage());
        Files.writeString(art, originalArt + "\n" + LEGACY);
        var legacy = StoryContentBundle.load(root);
        assertEquals(new PlaySound("door"), legacy.chapter().catalog().map("M01").events().stream()
            .filter(e -> e.id().equals("enter_inn")).findFirst().orElseThrow().actions().getFirst());

        Files.writeString(art, originalArt);
        String independentManifest = originalManifest + "presentation=content/presentation.json\n";
        Files.writeString(manifest, independentManifest);
        Path file = root.resolve("content/presentation.json");
        Files.writeString(file, JSON);
        var independent = StoryContentBundle.load(root);
        assertEquals("content/presentation.json", independent.manifest().presentation());
        assertTrue(independent.manifest().files().contains(independent.manifest().presentation()));
        var action = new ActionRecord(1, "player", "enemy", Outcome.SKILL, 1, "damage", List.of(),
            "slash", SkillDefinition.Effect.DAMAGE, List.of());
        assertEquals(legacy.art().battleEffects(), independent.art().battleEffects());
        assertEquals(legacy.art().battlePresentation().profile(action), independent.art().battlePresentation().profile(action));
        assertEquals(legacy.audioAssets().plan(), independent.audioAssets().plan());
        assertArrayEquals(wav, independent.audioAssets().file(independent.audioAssets().plan().scenes().get("door")).readBytes());
        assertEquals(before.base().battle(), independent.base().battle());
        assertEquals(1, independent.audioAssets().fileCount());
        assertEquals("audio/door.wav", independent.audioAssets().plan().music().get("night"));
        assertEquals("audio/door.wav", independent.audioAssets().plan().ambience().get("wind"));

        Path home = directory.resolve("home");
        String installed = ContentInstallation.install(home, root);
        ContentInstallation.activate(home, installed);
        assertArrayEquals(Files.readAllBytes(file), Files.readAllBytes(ContentInstallation.resolve(home)
            .resolve("content/presentation.json")));

        Files.writeString(art, originalArt + "\naudio.scene.door=audio/door.wav\n");
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(art, originalArt);
        for (String invalid : List.of(JSON.replace("\"format\": 1", "\"format\": 2"),
            JSON.replace("\"windupMs\":200", "\"windupMs\":\"200\""),
            JSON.replace("\"windupMs\":200", "\"windupMs\":200,\"windupMs\":201"),
            JSON.replace("\"impactEffect\":\"flash\"", "\"impactEffect\":\"unknown\""),
            JSON.replace("\"scenes\":{\"door\":", "\"scenes\":{\"other\":"))) {
            assertNotEquals(JSON, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.delete(file);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }
}
