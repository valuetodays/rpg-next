package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.EventDefinition.Pose;
import com.valuetodays.rpgnext.core.content.GameSession;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ActorSpriteAssetsTest {
    @TempDir Path directory;

    @Test void bundledTemplatesProvideFourDirectionsThreeFramesAndShareAtlas() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var sprites = bundle.actorSprites();
        assertEquals(1, sprites.images().size());
        for (var role : StoryArtPlan.Role.values()) {
            for (var direction : Direction.values()) {
                for (int frame = 0; frame < 3; frame++) {
                    var selected = sprites.frame("test", role, direction, frame, Pose.STANDING);
                    assertNotNull(selected);
                    assertEquals(32, selected.rect().width());
                    assertEquals(64, selected.rect().height());
                }
            }
        }
        var selected = sprites.frame("player", bundle.art().role("player"), Direction.RIGHT, 2, Pose.WOUNDED);
        assertEquals(new ActorSpriteAssets.Rect(64, 128, 32, 64), selected.rect());
        assertEquals(Pose.STANDING, selected.transform());
        var png = ImageIO.read(new ByteArrayInputStream(sprites.images().get(selected.image()).png()));
        assertTrue(png.getColorModel().hasAlpha());
        assertEquals(0, png.getRGB(0, 0) >>> 24);
    }

    @Test void unprovidedTreatmentPoseKeepsTheSameUprightActorFrameInEveryDirection() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var sprites = bundle.actorSprites();
        assertEquals("char_b", bundle.art().identityForActor("liuqinghe"));
        for (var direction : Direction.values()) {
            for (int index = 0; index < 3; index++) {
                for (String actor : java.util.List.of("liuqinghe", "char_b")) {
                    var standing = sprites.frame(actor, bundle.art().role(actor), direction, index, Pose.STANDING);
                    var treatment = sprites.frame(actor, bundle.art().role(actor), direction, index, Pose.TREATING);
                    assertEquals(standing, treatment);
                    assertEquals(Pose.STANDING, treatment.transform());
                    assertEquals(32, treatment.rect().width());
                    assertEquals(64, treatment.rect().height());
                }
            }
        }
        // The procedural fallback shares this policy; unrelated poses are not normalized away.
        for (var pose : Pose.values()) {
            assertEquals(pose == Pose.TREATING || pose == Pose.WOUNDED ? Pose.STANDING : pose, ActorSpriteAssets.fallbackTransform(pose));
        }
    }

    @Test void woundedActorKeepsUprightFrameInIndependentInnAtlas() throws Exception {
        var bundle = ExternalPresentationCandidateTest.candidate(directory.resolve("inn"));
        var sprites = bundle.actorSprites();
        var role = bundle.art().role("xuyan");
        for (var direction : Direction.values()) {
            for (int frame = 0; frame < 3; frame++) {
                var upright = sprites.frame("xuyan", role, direction, frame, Pose.STANDING);
                assertEquals("actors/xuyan-N01-W01-96x256.png", upright.image());
                assertEquals(upright, sprites.frame("xuyan", role, direction, frame, Pose.WOUNDED));
                assertEquals(Pose.RESTING, sprites.frame("xuyan", role, direction, frame, Pose.RESTING).transform());
            }
        }
    }

    @Test void externalActorCanReplaceOneTemplateUserAndProvideOwnPoseFrames() throws Exception {
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        var original = StoryContentBundle.load(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("actors/temporary-roles.png",
            "actors/temporary-roles.png,actors/hero.png"));
        Path art = root.resolve(original.manifest().art());
        Files.writeString(art, Files.readString(art).replace("sprites=sword", "sprites=hero,sword")
            + "\nactorSprite.char_a=hero\nsprite.hero.image=actors/hero.png\nsprite.hero.size=96,512"
            + "\nsprite.hero.standing=0,0,32,64\nsprite.hero.pose.TREATING=0,256,32,64\nsprite.hero.pose.WOUNDED=0,256,32,64\n");
        var image = new BufferedImage(96, 512, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(32, 256 + 192, 0xff123456);
        assertTrue(ImageIO.write(image, "png", root.resolve("actors/hero.png").toFile()));
        var updated = StoryContentBundle.load(root);
        var sprites = updated.actorSprites();
        assertEquals("char_a", updated.art().identityForActor("player"));
        assertEquals("char_b", updated.art().identityForActor("liuqinghe"));
        var frame = sprites.frame("player", updated.art().role("player"), Direction.UP, 1, Pose.TREATING);
        assertEquals(frame, sprites.frame("player", updated.art().role("player"), Direction.UP, 1, Pose.WOUNDED));
        assertEquals(frame, sprites.frame("char_a", updated.art().role("char_a"), Direction.UP, 1, Pose.TREATING));
        assertEquals("actors/hero.png", frame.image());
        assertEquals(new ActorSpriteAssets.Rect(32, 448, 32, 64), frame.rect());
        assertEquals(Pose.STANDING, frame.transform());
        assertEquals(0xff123456, ImageIO.read(new ByteArrayInputStream(sprites.images().get(frame.image()).png()))
            .getRGB(frame.rect().x(), frame.rect().y()));
        var fallback = sprites.frame("player", updated.art().role("player"), Direction.UP, 1, Pose.RESTING);
        assertEquals("actors/hero.png", fallback.image());
        assertEquals(new ActorSpriteAssets.Rect(32, 192, 32, 64), fallback.rect());
        assertEquals(Pose.RESTING, fallback.transform());
        assertEquals("actors/temporary-roles.png",
            sprites.frame("other", StoryArtPlan.Role.SWORD, Direction.UP, 1, Pose.TREATING).image());
        var before = GameSession.forChapter(original.base(), original.chapter());
        var after = GameSession.forChapter(updated.base(), updated.chapter());
        before.newGame();
        after.newGame();
        assertEquals(before.runtime().map().id(), after.runtime().map().id());
        assertEquals(before.runtime().movement().position("player"), after.runtime().movement().position("player"));
        assertEquals(before.canSave(), after.canSave());
        assertEquals(before.hero().hp(), after.hero().hp());
    }

    @Test void leaderAppearanceUsesCanonicalAlternateAndPreservesDefaultSlotOverride() throws Exception {
        Path root = directory.resolve("leader-art");
        StoryContentBundle.exportBundled(root);
        var original = StoryContentBundle.load(root);
        Path art = root.resolve(original.manifest().art());
        Files.writeString(art, Files.readString(art) + "\nactorSprite.player=guard\nactorSprite.char_b=healer\n");
        var bundle = StoryContentBundle.load(root);
        var session = GameSession.forChapter(bundle.base(), bundle.chapter());
        session.newGame();
        var baseline = session.snapshot();
        var primary = MapLeaderAppearance.resolve(bundle.art(), session);
        assertEquals("player", primary.spriteActor());
        assertEquals(session.playerName(), primary.name());
        var other = MapLeaderAppearance.resolve(bundle.art(), "char_b", "改名测试");
        assertEquals("char_b", other.spriteActor());
        assertEquals("改名测试", other.name());
        var sprites = bundle.actorSprites();
        for (var direction : Direction.values()) {
            for (int index = 0; index < 3; index++) {
                var firstFrame = sprites.frame(primary.spriteActor(), bundle.art().role(primary.spriteActor()),
                    direction, index, Pose.STANDING);
                var otherFrame = sprites.frame(other.spriteActor(), bundle.art().role(other.spriteActor()),
                    direction, index, Pose.STANDING);
                assertNotNull(firstFrame);
                assertNotNull(otherFrame);
                assertEquals(sprites.frame("player", bundle.art().role("player"), direction, index, Pose.STANDING),
                    firstFrame);
                assertEquals(sprites.frame("char_b", bundle.art().role("char_b"), direction, index, Pose.STANDING),
                    otherFrame);
                assertNotEquals(firstFrame, otherFrame);
                // The primary's local sprite override must not be inherited by other leaders.
                assertNotEquals(sprites.frame("char_a", bundle.art().role("char_a"), direction, index, Pose.STANDING),
                    firstFrame);
            }
        }
        assertEquals(baseline, session.snapshot());
    }

    @Test void invalidMappingsAndPngAreRejectedBeforeRendering() throws Exception {
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        var original = StoryContentBundle.load(root);
        Path art = root.resolve(original.manifest().art());
        String valid = Files.readString(art);
        for (String invalid : new String[]{
            valid + "\nactorSprite.player=unknown\n",
            valid + "\nactorSprite.unknown=sword\n",
            valid + "\nroleSprite.SWORD=sword\n",
            valid.replace("sprite.sword.standing=0,0,32,64", "sprite.sword.standing=0,2304,32,64"),
            valid.replace("sprite.sword.image=actors/temporary-roles.png", "sprite.sword.image=actors/unknown.png")}) {
            Files.writeString(art, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(art, valid);
        Path png = root.resolve("actors/temporary-roles.png");
        assertTrue(ImageIO.write(new BufferedImage(96, 2304, BufferedImage.TYPE_INT_RGB), "png", png.toFile()));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }

    @Test void oldArtWithoutSpriteKeysStillUsesProceduralFallback() throws Exception {
        var original = StoryContentBundle.load((Path) null);
        try (var input = ActorSpriteAssetsTest.class.getResourceAsStream("/content/chapter-01-story-art.properties")) {
            String text = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            String old = text.substring(0, text.indexOf("# Shared placeholder atlas."));
            var plan = StoryArtPlan.load(original.base(), original.chapter(), new java.io.StringReader(old));
            var sprites = ActorSpriteAssets.load(plan.spritePlan(), original.manifest(),
                path -> { throw new IOException("No PNG required for old art"); });
            assertTrue(sprites.images().isEmpty());
            assertNull(sprites.frame("player", plan.role("player"), Direction.DOWN, 0, Pose.STANDING));
        }
    }
}
