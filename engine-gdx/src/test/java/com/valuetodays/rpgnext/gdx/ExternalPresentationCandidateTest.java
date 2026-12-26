package com.valuetodays.rpgnext.gdx;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ExternalPresentationCandidateTest {
    @TempDir Path directory;

    // Replay the shipped B5a manifest and presentation files on the cumulative map fixture.
    // Keep the actual herb sprite, but stand in for all other private art at its declared size.
    static StoryContentBundle candidate(Path root) throws IOException {
        var base = VillageWestPathTest.candidate(root).manifest();
        copy("b5a/content-pack.properties", root.resolve("content-pack.properties"));
        copy("b5a/chapter-01-story-art.properties", root.resolve(base.art()));
        copy("b5a/presentation.json", root.resolve("content/presentation.json"));
        copy("b5a/chapter-01-qingxi-b2.tsj", root.resolve("tilesets/chapter-01-qingxi-b2.tsj"));
        copy("b4/white-edge.png", root.resolve("objects/white-edge.png"));
        for (var map : base.maps().values()) {
            Path path = root.resolve(map);
            Files.writeString(path, Files.readString(path).replace("chapter-01-blockout.tsj", "chapter-01-qingxi-b2.tsj"));
        }
        Path chapter = root.resolve(base.chapter());
        Files.writeString(chapter, Files.readString(chapter) + "\n" + fixture("chapter-extra.properties"));
        for (String row : fixture("sizes.csv").lines().toList()) {
            var fields = row.split(",");
            Path path = root.resolve(fields[0]);
            Files.createDirectories(path.getParent());
            var image = new BufferedImage(Integer.parseInt(fields[1]), Integer.parseInt(fields[2]), BufferedImage.TYPE_INT_ARGB);
            assertTrue(ImageIO.write(image, "png", path.toFile()));
        }
        return StoryContentBundle.load(root);
    }

    private static void copy(String name, Path path) throws IOException {
        Files.createDirectories(path.getParent());
        try (var stream = Objects.requireNonNull(ExternalPresentationCandidateTest.class.getResourceAsStream("/" + name))) {
            Files.copy(stream, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String fixture(String name) throws IOException {
        try (var stream = Objects.requireNonNull(ExternalPresentationCandidateTest.class.getResourceAsStream("/b5a/" + name))) {
            return new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    @Test void herbAndInventoryArtCoexistAndMixedLegacyKeysStillFail() throws IOException {
        Path root = directory.resolve("pack");
        var pack = candidate(root);
        assertEquals("content/presentation.json", pack.manifest().presentation());
        assertEquals("icons/q02_herb.png", pack.staticImages().require("story_q02_herb").path());
        assertEquals("objects/white-edge.png", pack.staticImages().require("white_edge_herb").path());
        Path art = root.resolve(pack.manifest().art());
        Files.writeString(art, Files.readString(art) + "\nstaticImages=white_edge_herb\n");
        var error = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(error.getMessage().contains("Legacy and independent presentation keys cannot be mixed"));
    }
}
