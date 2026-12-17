package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;

class BattleEffectAssetsTest {
    @TempDir Path directory;
    private static final String EFFECT = """
        battleEffects=sweep
        battleEffect.sweep.image=effects/test.png
        battleEffect.sweep.size=48,16
        battleEffect.sweep.strip=0,0,16,16,3
        battleEffect.sweep.drawSize=32,32
        battleSkill.slash.windupMs=200
        battleSkill.slash.travelMs=500
        battleSkill.slash.recoveryMs=300
        battleSkill.slash.motion=STATIONARY
        battleSkill.slash.cue=DEFAULT
        battleSkill.slash.windupEffect=sweep
        battleSkill.slash.travelEffect=sweep
        battleSkill.slash.impactEffect=sweep
        """;

    private static ActionRecord cast() {
        return new ActionRecord(1, "caster", null, Outcome.SKILL, 0, "damage", List.of(), "slash",
            SkillDefinition.Effect.DAMAGE, List.of(
                new TargetImpact("left", -8, 0, Set.of(), Set.of(), false),
                new TargetImpact("right", -4, 0, Set.of(), Set.of(), false)));
    }

    private static void png(Path path, int width, int type) throws IOException {
        var image = new BufferedImage(width, 16, type);
        image.setRGB(4, 4, 0x80ff0000);
        assertTrue(ImageIO.write(image, "png", path.toFile()));
    }

    @Test void externalSpriteClipsAreValidatedAndPlacedForEachActualTarget() throws Exception {
        Path root = directory.resolve("外置 effects");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        assertTrue(before.battleEffects().images().isEmpty());
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        String originalManifest = Files.readString(manifest);
        String withAsset = originalManifest.stripTrailing() + ",effects/test.png\n";
        Files.writeString(manifest, withAsset);
        Path file = root.resolve(before.manifest().art());
        String original = Files.readString(file);
        Files.writeString(file, original + "\n" + EFFECT);
        Path image = root.resolve("effects/test.png");
        Files.createDirectories(image.getParent());
        png(image, 48, BufferedImage.TYPE_INT_ARGB);
        var changed = StoryContentBundle.load(root);
        assertEquals(before.base().battle(), changed.base().battle());
        var assets = changed.battleEffects();
        assertEquals(Set.of("effects/test.png"), assets.images().keySet());
        var action = cast();
        var profile = changed.art().battlePresentation().profile(action);
        var origin = new BattleEffectAssets.Point(100, 100);
        var left = new BattleEffectAssets.Point(20, 80);
        var right = new BattleEffectAssets.Point(200, 140);
        var anchors = Map.of("caster", origin, "left", left, "right", right,
            "unaffected", new BattleEffectAssets.Point(300, 300));
        var windup = assets.draws(action, profile, BattlePlayback.Phase.WINDUP, 0, anchors);
        assertEquals(1, windup.size());
        assertEquals(origin, windup.getFirst().center());
        assertEquals(new BattleEffectAssets.Rect(0, 0, 16, 16), windup.getFirst().rect());
        var travel = assets.draws(action, profile, BattlePlayback.Phase.TRAVEL, .5, anchors);
        assertEquals(2, travel.size());
        assertEquals(new BattleEffectAssets.Point(60, 90), travel.get(0).center());
        assertEquals(new BattleEffectAssets.Point(150, 120), travel.get(1).center());
        assertTrue(travel.get(0).flipX());
        assertFalse(travel.get(1).flipX());
        assertEquals(new BattleEffectAssets.Rect(16, 0, 16, 16), travel.getFirst().rect());
        var hit = assets.draws(action, profile, BattlePlayback.Phase.RECOVERY, 1, anchors);
        assertEquals(List.of(left, right), hit.stream().map(BattleEffectAssets.Draw::center).toList());
        assertEquals(new BattleEffectAssets.Rect(32, 0, 16, 16), hit.getFirst().rect());
        assertTrue(assets.draws(action, profile, BattlePlayback.Phase.FINISHED, 1, anchors).isEmpty());
        assertTrue(assets.draws(action, BattlePresentationPlan.DEFAULT.profile(action),
            BattlePlayback.Phase.TRAVEL, .5, anchors).isEmpty());
        assertTrue(StoryContentBundle.load((Path) null).battleEffects().images().isEmpty());

        for (String invalid : List.of(EFFECT.replace("0,0,16,16,3", "0,0,16,16,4"),
            EFFECT.replace("impactEffect=sweep", "impactEffect=missing"),
            EFFECT.replace("travelMs=500", "travelMs=0"),
            EFFECT.replace("battleEffects=sweep", "battleEffects=sweep,sweep"),
            EFFECT.replace("drawSize=32,32", "drawSize=0,32"))) {
            Files.writeString(file, original + "\n" + invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(file, original + "\n" + EFFECT);
        Files.writeString(manifest, originalManifest);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(manifest, withAsset);
        png(image, 32, BufferedImage.TYPE_INT_ARGB);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        png(image, 48, BufferedImage.TYPE_INT_RGB);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.delete(image);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }
}
