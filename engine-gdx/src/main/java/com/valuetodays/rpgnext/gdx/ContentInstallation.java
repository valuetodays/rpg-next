package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;

/** Offline content publication. Version directories are immutable by convention, never overwritten. */
public final class ContentInstallation {
    private ContentInstallation() {}

    private static String revision(String value) {
        // Avoid Windows device names, aliases and trailing periods.
        if (value == null || !value.matches("[a-z0-9][a-z0-9_.-]{0,79}")
            || value.endsWith(".") || value.matches("(con|prn|aux|nul|com[1-9]|lpt[1-9])(?:\\..*)?")) {
            throw new IllegalArgumentException("Invalid installation revision: " + value);
        }
        return value;
    }

    private static Path versions(Path home) throws IOException {
        Path root = home.toRealPath();
        Path versions = root.resolve("versions");
        if (!Files.isDirectory(versions, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Missing or linked content versions directory: " + versions);
        }
        Path real = versions.toRealPath();
        if (!real.getParent().equals(root)) {
            throw new IOException("Content versions escapes home: " + versions);
        }
        return real;
    }

    private static Path candidate(Path home, String id) throws IOException {
        Path versions = versions(home);
        Path target = versions.resolve(revision(id));
        if (!Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Missing or linked content revision: " + id);
        }
        Path real = target.toRealPath();
        if (!real.getParent().equals(versions)) {
            throw new IOException("Content revision escapes versions directory: " + id);
        }
        var bundle = StoryContentBundle.load(real);
        if (!bundle.manifest().revision().equals(id)) {
            throw new IOException("Directory and manifest revision differ: " + id);
        }
        return real;
    }

    public static Path resolve(Path home) throws IOException {
        Path pointer = home.resolve("active.txt");
        if (!Files.isRegularFile(pointer, LinkOption.NOFOLLOW_LINKS) || Files.size(pointer) > 128) {
            throw new IOException("Missing or invalid active content pointer: " + pointer);
        }
        String value = Files.readString(pointer, StandardCharsets.UTF_8).strip();
        return candidate(home, revision(value));
    }

    /** Copy only declared files from one source into private staging, validate, then publish. */
    public static String install(Path home, Path sourceDirectory) throws IOException {
        var source = sourceDirectory == null
            ? StoryContentBundle.bundled(ContentInstallation.class.getClassLoader())
            : StoryContentBundle.directory(sourceDirectory);
        var manifest = StoryContentBundle.manifest(source);
        String id = revision(manifest.revision());
        Files.createDirectories(home);
        Files.createDirectories(home.resolve("versions"));
        Path versions = versions(home);
        Path target = versions.resolve(id);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Content revision already installed: " + id);
        }
        Path stage = Files.createTempDirectory(versions, ".stage-");
        try {
            for (String path : manifest.files()) {
                Path output = stage.resolve(path);
                Files.createDirectories(output.getParent());
                try (var input = source.open(path)) {
                    Files.copy(input, output);
                }
            }
            var staged = StoryContentBundle.load(stage);
            if (!staged.manifest().equals(manifest)) {
                throw new IOException("Content manifest changed during installation");
            }
            // Require atomic publication on the same filesystem. Offline single writer.
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Content revision already installed: " + id);
            }
            Files.move(stage, target, StandardCopyOption.ATOMIC_MOVE);
            return id;
        } finally {
            if (Files.exists(stage)) {
                try (var walk = Files.walk(stage)) {
                    for (var path : walk.sorted(Comparator.reverseOrder()).toList()) {
                        Files.deleteIfExists(path);
                    }
                }
            }
        }
    }

    /** Validate candidate fully before replacing active.txt atomically. Old version remains installed. */
    public static void activate(Path home, String id) throws IOException {
        candidate(home, id);
        Path root = home.toRealPath();
        Path pointer = root.resolve("active.txt");
        if (Files.exists(pointer, LinkOption.NOFOLLOW_LINKS)
            && !Files.isRegularFile(pointer, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Invalid active content pointer: " + pointer);
        }
        Path temp = Files.createTempFile(root, ".active-", ".tmp");
        try {
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                var bytes = ByteBuffer.wrap((id + "\n").getBytes(StandardCharsets.UTF_8));
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
            Files.move(temp, pointer, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static String initialize(Path home) throws IOException {
        if (Files.exists(home.resolve("active.txt"), LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Content home already initialized: " + home);
        }
        String id = install(home, null);
        activate(home, id);
        return id;
    }
}
