package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/** Development only. Neither source scripts nor saves are taken from a previous trial. */
public final class IntegratedPlaytest {
    private IntegratedPlaytest() {}

    static List<String> inventory() throws IOException {
        try (var in = Objects.requireNonNull(IntegratedPlaytest.class.getResourceAsStream("/playtest/art.sha256"))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }

    static List<Path> candidates(Path parent, String override) {
        if (override != null && !override.isBlank()) {
            Path path = Path.of(override);
            return List.of(Files.isDirectory(path.resolve("content-pack")) ? path.resolve("content-pack") : path);
        }
        return List.of("d", "c24", "c", "b5a").stream()
            .map(version -> parent.resolve("chapter-01-art-d26-09c3-" + version).resolve("content-pack")).toList();
    }

    static Path installArt(List<Path> sources, List<String> inventory, Path output) throws Exception {
        PlaytestAudit.inventory(inventory);
        var errors = new ArrayList<String>();
        var sha = MessageDigest.getInstance("SHA-256");
        for (Path source : sources) {
            var images = new java.util.LinkedHashMap<String, byte[]>();
            try {
                var base = source.toRealPath();
                for (String row : inventory) {
                    String name = row.substring(65);
                    Path file = base.resolve(name).toRealPath();
                    if (!file.startsWith(base) || !Files.isRegularFile(file) || Files.size(file) > 16_777_216) {
                        throw new IOException("Invalid art file " + name);
                    }
                    byte[] bytes = Files.readAllBytes(file);
                    if (!HexFormat.of().formatHex(sha.digest(bytes)).equals(row.substring(0, 64))) {
                        throw new IOException("Unexpected SHA-256 for " + name);
                    }
                    images.put(name, bytes);
                }
            } catch (IOException problem) {
                errors.add(source + " -> " + problem.getMessage());
                continue;
            }
            for (var image : images.entrySet()) {
                var destination = output.resolve(image.getKey());
                Files.createDirectories(destination.getParent());
                Files.write(destination, image.getValue());
            }
            return source;
        }
        throw new IOException("No compatible art. Set RPG_NEXT_ART_PACK to an extracted D, C24, C or B5a content-pack.\n"
            + String.join("\n", errors));
    }

    static StoryContentBundle assemble(Path output, List<Path> sources, List<String> inventory) throws Exception {
        // Replay the same checked-in map deltas, bindings and script hashes as the D regression.
        var current = QuestHandoffTest.presentationCandidate(output);
        Path art = output.resolve(current.manifest().art());
        try (var in = Objects.requireNonNull(IntegratedPlaytest.class.getResourceAsStream("/playtest/dialogue.properties"))) {
            Files.writeString(art, "\n" + new String(in.readAllBytes(), StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.APPEND);
        }
        Path manifest = output.resolve("content-pack.properties");
        Files.writeString(manifest, Files.readString(manifest).replace("chapter-01-art-d26-09c3-d",
            "chapter-01-integrated-01"));
        // Reject partial inventories before a fixture image can masquerade as installed art.
        PlaytestAudit.matchImages(current.manifest().assets(), inventory);
        Path source = installArt(sources, inventory, output);
        var bundle = StoryContentBundle.load(output);
        System.out.println("PLAYTEST_AUDIT=" + PlaytestAudit.inspect(bundle));
        System.out.println("PLAYTEST_ART=" + source + " files=" + inventory.size());
        System.out.println("PLAYTEST_REVISION=" + bundle.manifest().revision());
        return bundle;
    }

    public static void main(String[] args) throws Exception {
        boolean check = args.length == 1 && args[0].equals("--check");
        var entry = check ? null : args.length == 0 ? PlaytestEntry.choose() : PlaytestEntry.parse(args);
        if (!check && entry == null) {
            return;
        }
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        Path run = Files.createTempDirectory("rpg-next-integrated-");
        try {
            if (!check) {
                System.out.println("PLAYTEST_ENTRY=" + entry);
                if (entry.id().equals("11")) {
                    DebugRoomLauncher.main(new String[0]);
                    return;
                }
            }
            Path parent = Path.of("").toAbsolutePath().resolveSibling("rpg-next-art").resolve("integration-candidates");
            Path output = run.resolve("content-pack");
            var bundle = assemble(output, candidates(parent, System.getenv("RPG_NEXT_ART_PACK")), inventory());
            if (check || entry.map() != null) {
                var saves = PlaytestEntry.prepare(bundle, run.resolve("route"));
                System.out.println("PLAYTEST_CHECKPOINTS=" + saves.size());
                if (!check) {
                    DebugWalkLauncher.launch(output, run, saves.get(Integer.parseInt(entry.id())));
                }
            } else {
                DebugWalkLauncher.launch(output, run, null);
            }
        } finally {
            try (var paths = Files.walk(run)) {
                for (Path file : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(file);
                }
            }
            System.out.println("END " + Instant.now() + " elapsed=" + (System.nanoTime() - start) / 1_000_000 + "ms");
        }
    }
}
