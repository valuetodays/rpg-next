package com.valuetodays.rpgnext.gdx;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TiledAtlasAssetsTest {
    @TempDir Path directory;

    @Test void actualExternalAtlasBytesReachTheRenderPlanWithoutChangingCollision() throws Exception {
        var bundled = StoryContentBundle.load((Path) null);
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        var atlas = before.atlases().map("M01");
        assertSame(atlas, before.atlases().map("M02"));
        assertEquals(new TiledAtlasAssets.Rect(0, 0, 32, 32), atlas.rectangle(0));
        assertEquals(new TiledAtlasAssets.Rect(224, 32, 32, 32), atlas.rectangle(15));
        assertThrows(IllegalArgumentException.class, () -> atlas.rectangle(16));
        var image = new BufferedImage(atlas.width(), atlas.height(), BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xffbc2714);
        assertTrue(ImageIO.write(image, "png", root.resolve(atlas.path()).toFile()));
        var after = StoryContentBundle.load(root);
        assertEquals(0xffbc2714, ImageIO.read(new ByteArrayInputStream(after.atlases().map("M01").png())).getRGB(0, 0));
        assertArrayEquals(bundled.atlases().map("M01").png(), before.atlases().map("M01").png());
        assertFalse(java.util.Arrays.equals(atlas.png(), after.atlases().map("M01").png()));
        assertEquals(before.maps().map("M01").collision().isWalkable(new com.valuetodays.rpgnext.core.TilePosition(9, 17)),
            after.maps().map("M01").collision().isWalkable(new com.valuetodays.rpgnext.core.TilePosition(9, 17)));
    }

    @Test void invalidOrWrongSizedPngFailsAtStartup() throws Exception {
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        var path = root.resolve(StoryContentBundle.load(root).atlases().map("M01").path());
        Files.writeString(path, "not a PNG");
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(ImageIO.write(new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB), "png", path.toFile()));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }

    @Test void tilesetReferencesMustStayInPackAndBeDeclared() throws Exception {
        assertEquals("tilesets/chapter-01-blockout.tsj",
            TiledAtlasAssets.resolve("maps/chapter-01/m01.tmj", "../../tilesets/chapter-01-blockout.tsj"));
        assertThrows(IllegalArgumentException.class,
            () -> TiledAtlasAssets.resolve("maps/m01.tmj", "../../outside.tsj"));
        assertThrows(IllegalArgumentException.class,
            () -> TiledAtlasAssets.resolve("maps/m01.tmj", "C:/outside.tsj"));
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        Path tsj = root.resolve("tilesets/chapter-01-blockout.tsj");
        String valid = Files.readString(tsj);
        Files.writeString(tsj, valid.replace("chapter-01-blockout.png", "other.png"));
        Files.copy(root.resolve("tilesets/chapter-01-blockout.png"), root.resolve("tilesets/other.png"));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(tsj, valid.replace("\"tilecount\": 16", "\"tilecount\": 1"));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }
}
