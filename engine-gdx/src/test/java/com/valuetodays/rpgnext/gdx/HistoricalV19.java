package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Complete test-only frozen v19 pack. Never falls through to current bundled resources. */
final class HistoricalV19 {
    static final String REVISION = "chapter-01-classified-v19";
    private static final String PREFIX = "/fixtures/f10-07b2b1/v19/";

    private HistoricalV19() {}

    static StoryContentBundle.Source source() {
        return path -> {
            var input = HistoricalV19.class.getResourceAsStream(PREFIX + path);
            if (input == null) {
                throw new IOException("Missing frozen v19 resource: " + path);
            }
            return input;
        };
    }

    static StoryContentBundle load() throws IOException {
        return StoryContentBundle.load(source());
    }

    static void export(Path root) throws IOException {
        var pack = load();
        if (!REVISION.equals(pack.manifest().revision())) {
            throw new IOException("Unexpected frozen v19 revision");
        }
        Files.createDirectory(root);
        for (String path : pack.manifest().files()) {
            Path target = root.resolve(path);
            Files.createDirectories(target.getParent());
            try (var input = source().open(path)) {
                Files.copy(input, target);
            }
        }
        StoryContentBundle.load(root);
    }

    static String installAndActivate(Path home, Path sourceDirectory) throws IOException {
        export(sourceDirectory);
        String revision = ContentInstallation.install(home, sourceDirectory);
        ContentInstallation.activate(home, revision);
        return revision;
    }
}
