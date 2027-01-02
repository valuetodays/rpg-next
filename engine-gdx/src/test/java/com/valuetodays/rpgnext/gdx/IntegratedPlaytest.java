package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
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

    // Reverse only the B2 wooden overlays on actual portal cells in the generated copy.
    // Keep the underlying ground, outer thresholds, furniture and all object layers intact.
    static void restorePortalFloors(Path output, StoryContentBundle current) throws IOException {
        List<String> changes;
        try (var in = Objects.requireNonNull(IntegratedPlaytest.class.getResourceAsStream("/b2/doors.csv"))) {
            changes = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList();
        }
        for (var row : changes) {
            String[] fields = row.split(",");
            if (!fields[1].equals("Ground Decoration") || !fields[4].equals("0") || !fields[5].equals("4")) {
                continue;
            }
            String id = fields[0];
            int x = Integer.parseInt(fields[2]);
            int y = Integer.parseInt(fields[3]);
            var map = current.maps().map(id);
            if (current.portals().get(id).stream().noneMatch(marker ->
                    marker.tile().x() == x && marker.tile().y() == map.height() - 1 - y)) {
                throw new IOException("B2 threshold no longer matches a portal: " + row);
            }
            Path path = output.resolve(current.manifest().maps().get(id));
            var json = new JsonReader().parse(Files.readString(path));
            var layer = json.get("layers").child;
            while (layer != null && !fields[1].equals(layer.getString("name"))) {
                layer = layer.next;
            }
            int index = y * map.width() + x;
            if (layer == null || layer.get("data").get(index).asInt() != 4) {
                throw new IOException("Unexpected B2 decoration: " + row);
            }
            layer.get("data").get(index).set(0L, null);
            Files.writeString(path, json.toJson(JsonWriter.OutputType.json));
        }
    }

    /** Match literal SAY fields in the temporary, digest-checked script before changing any row. */
    static void reviseDialogue(Path chapter, List<String> edits) throws IOException {
        var lines = Files.readAllLines(chapter);
        var positions = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < lines.size(); i++) {
            int separator = lines.get(i).indexOf('=');
            if (separator > 0) {
                positions.merge(lines.get(i).substring(0, separator), i, (first, duplicate) -> -1);
            }
        }
        var seen = new java.util.HashSet<String>();
        for (String edit : edits) {
            String[] pair = edit.split("=", 2);
            if (pair.length != 2 || !pair[0].matches("map\\.[\\w-]+\\.event\\.[\\w-]+\\.action\\.[1-9]\\d*\\.text")
                    || !seen.add(pair[0])) {
                throw new IOException("Invalid or repeated dialogue key: " + pair[0]);
            }
            String key = pair[0];
            String step = key.substring(0, key.length() - 4);
            String[] fields = pair[1].split("\\|", -1);
            int type = positions.getOrDefault(step + "type", -1);
            int speaker = positions.getOrDefault(step + "speaker", -1);
            int index = positions.getOrDefault(key, -1);
            if (fields.length != 3 || type < 0 || speaker < 0 || index < 0
                    || !lines.get(type).equals(step + "type=SAY")
                    || !lines.get(speaker).equals(step + "speaker=" + fields[0])
                    || !lines.get(index).equals(key + "=" + fields[1])
                    || fields[2].isBlank() || fields[2].equals(fields[1])
                    || fields[2].contains("\\") || fields[2].contains("<") || fields[2].contains(">")
                    || fields[2].contains("\n") || fields[2].contains("\r")) {
                throw new IOException("Missing, ambiguous or stale dialogue: " + key);
            }
            lines.set(index, key + "=" + fields[2]);
        }
        if (seen.isEmpty()) {
            throw new IOException("Empty wording list");
        }
        Files.writeString(chapter, String.join("\n", lines) + "\n");
    }

    /** Apply only colour tags to exact SAY rows in the temporary script, after the D digest check. */
    static void highlightDialogue(Path chapter, List<String> highlights) throws IOException {
        var lines = Files.readAllLines(chapter);
        for (String entry : highlights) {
            int separator = entry.indexOf('=');
            if (separator < 0 || !entry.substring(0, separator).endsWith(".text")) {
                throw new IOException("Expected a dialogue text property: " + entry);
            }
            String key = entry.substring(0, separator);
            String marked = entry.substring(separator + 1);
            var rich = UiRichText.dialogue(marked);
            String original = key + "=" + rich.plainText();
            int index = lines.indexOf(original);
            if (index < 0 || index != lines.lastIndexOf(original)
                    || !lines.contains(key.substring(0, key.length() - ".text".length()) + ".type=SAY")
                    || rich.spans().stream().anyMatch(span -> span.icon() != null)
                    || rich.spans().stream().noneMatch(span -> span.tone() != UiRichText.Tone.PLAIN)) {
                throw new IOException("Missing, ambiguous or invalid dialogue highlight: " + key);
            }
            lines.set(index, entry);
        }
        Files.writeString(chapter, String.join("\n", lines) + "\n");
    }

    static StoryContentBundle assemble(Path output, List<Path> sources, List<String> inventory) throws Exception {
        // Replay the same checked-in map deltas, bindings and script hashes as the D regression.
        var current = QuestHandoffTest.presentationCandidate(output);
        restorePortalFloors(output, current);
        try (var in = Objects.requireNonNull(IntegratedPlaytest.class.getResourceAsStream("/playtest/wording.properties"))) {
            reviseDialogue(output.resolve(current.manifest().chapter()),
                new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
        }
        try (var in = Objects.requireNonNull(IntegratedPlaytest.class.getResourceAsStream("/playtest/highlights.properties"))) {
            var highlights = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            highlightDialogue(output.resolve(current.manifest().chapter()), highlights);
        }
        Path art = output.resolve(current.manifest().art());
        try (var in = Objects.requireNonNull(IntegratedPlaytest.class.getResourceAsStream("/playtest/busts.properties"))) {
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
            System.out.println("PLAYTEST_PRESENTATION=F30");
            System.out.println("PLAYTEST_WORDING=F36");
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
