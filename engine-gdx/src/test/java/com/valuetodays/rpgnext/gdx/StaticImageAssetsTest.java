package com.valuetodays.rpgnext.gdx;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StaticImageAssetsTest {
    @TempDir Path directory;

    private static final String JSON = """
        {"format":1,"staticImages":{
          "portrait_test":{"image":"actors/temporary-roles.png","size":[96,2304],
                           "region":[0,0,32,64],"drawSize":[40,80],"anchor":[20,0]},
          "icon_test":{"image":"actors/temporary-roles.png","size":[96,2304],
                       "region":[32,128,32,32],"drawSize":[32,32],"anchor":[16,16],"sampling":"NEAREST"},
          "large_test":{"image":"test/fixture.png","size":[128,256],
                        "region":[0,0,128,256],"drawSize":[224,336],"anchor":[112,0],"sampling":"LINEAR"}
        }}
        """;

    @Test void regionsShareImagesAndSupportDifferentProductionAndDrawSizes() throws Exception {
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        assertTrue(before.staticImages().definitions().isEmpty());
        assertTrue(before.staticImages().images().isEmpty());
        var manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).stripTrailing()
            + ",test/fixture.png\npresentation=content/presentation.json\n");
        Files.createDirectories(root.resolve("test"));
        var fixture = new BufferedImage(128, 256, BufferedImage.TYPE_INT_ARGB);
        fixture.setRGB(1, 2, 0x80778899);
        assertTrue(ImageIO.write(fixture, "png", root.resolve("test/fixture.png").toFile()));
        var file = root.resolve("content/presentation.json");
        Files.writeString(file, JSON);
        var after = StoryContentBundle.load(root);
        var assets = after.staticImages();
        assertEquals(before.base().battle(), after.base().battle());
        assertEquals(3, assets.definitions().size());
        assertEquals(2, assets.images().size());
        assertEquals(StaticImageAssets.Sampling.LINEAR, assets.images().get("test/fixture.png").sampling());
        var image = assets.images().get("test/fixture.png");
        assertEquals(0x80778899, ImageIO.read(new ByteArrayInputStream(image.png())).getRGB(1, 2));
        byte[] copy = image.png();
        copy[0] = 0;
        assertNotEquals(copy[0], image.png()[0]);

        var anchored = assets.anchored("portrait_test", 100, 80);
        assertEquals(new StaticImageAssets.Draw("actors/temporary-roles.png",
            new StaticImageAssets.Rect(0, 0, 32, 64), 80, 80, 40, 80), anchored);
        var contained = assets.contain("large_test", 10, 20, 64, 64);
        assertEquals(new StaticImageAssets.Draw("test/fixture.png",
            new StaticImageAssets.Rect(0, 0, 128, 256), 26, 20, 32, 64), contained);
        assertThrows(IllegalArgumentException.class, () -> assets.require("unknown"));
        assertThrows(IllegalArgumentException.class, () -> assets.require(null));
        assertThrows(IllegalArgumentException.class, () -> assets.contain("icon_test", 0, 0, 0, 1));

        Path home = directory.resolve("installed");
        String installed = ContentInstallation.install(home, root);
        ContentInstallation.activate(home, installed);
        assertEquals(anchored, StoryContentBundle.load(ContentInstallation.resolve(home))
            .staticImages().anchored("portrait_test", 100, 80));
    }

    @Test void invalidExplicitConfigurationAndPngAreRejected() throws Exception {
        Path root = directory.resolve("content");
        StoryContentBundle.exportBundled(root);
        var bundle = StoryContentBundle.load(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).stripTrailing()
            + ",test/fixture.png\npresentation=content/presentation.json\n");
        Files.createDirectories(root.resolve("test"));
        Path png = root.resolve("test/fixture.png");
        assertTrue(ImageIO.write(new BufferedImage(128, 256, BufferedImage.TYPE_INT_ARGB), "png", png.toFile()));
        Path file = root.resolve("content/presentation.json");
        Files.writeString(file, JSON);
        assertEquals(3, StoryContentBundle.load(root).staticImages().definitions().size());
        for (String invalid : List.of(
            JSON.replace("\"portrait_test\"", "\"icon_test\""),
            JSON.replace("[0,0,32,64]", "[95,0,32,64]"),
            JSON.replace("[112,0]", "[225,0]"),
            JSON.replace("[128,256]", "[129,256]"),
            JSON.replace("\"sampling\":\"NEAREST\"", "\"sampling\":\"LINEAR\""),
            JSON.replace("\"sampling\":\"LINEAR\"", "\"sampling\":\"UNKNOWN\""),
            JSON.replace("\"drawSize\":[40,80]", "\"drawSize\":[0,80]"),
            JSON.replace("actors/temporary-roles.png", "actors/unlisted.png"),
            JSON.replace("\"region\":[0,0,32,64]", "\"other\":[0,0,32,64]"))) {
            assertNotEquals(JSON, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(file, JSON);
        Path art = root.resolve(bundle.manifest().art());
        String originalArt = Files.readString(art);
        Files.writeString(art, originalArt + "\nstaticImages=legacy\n");
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(art, originalArt);
        assertTrue(ImageIO.write(new BufferedImage(128, 256, BufferedImage.TYPE_INT_RGB), "png", png.toFile()));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }
}
