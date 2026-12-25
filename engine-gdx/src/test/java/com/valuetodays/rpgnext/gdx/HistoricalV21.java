package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Complete test-only frozen v21 pack. Never falls through to current bundled resources. */
final class HistoricalV21 {
    static final String REVISION = "chapter-01-classified-v21";
    private static final String PREFIX = "/fixtures/f10-11c/v21/";

    private HistoricalV21() {}

    static StoryContentBundle.Source source() {
        return path -> {
            var input = HistoricalV21.class.getResourceAsStream(PREFIX + path);
            if (input == null) {
                throw new IOException("Missing frozen v21 resource: " + path);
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
            throw new IOException("Unexpected frozen v21 revision");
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
