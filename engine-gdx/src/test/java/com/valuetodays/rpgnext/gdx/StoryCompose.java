package com.valuetodays.rpgnext.gdx;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Offline only. An author edits one block per named segment, never generated action numbers. */
public final class StoryCompose {
    private record Ref(String label, String id) {}
    private record Route(String key, String prefix, String original, List<Ref> refs) {}
    private record Draft(String stamp, Map<String, List<String>> blocks) {
        String render() {
            var out = new StringBuilder(stamp).append('\n');
            blocks.forEach((id, steps) -> {
                out.append("\n@").append(id).append('\n');
                steps.forEach(out::append);
            });
            return out.toString();
        }
    }

    private final StoryDiff.Pack pack;
    private final String chapter;
    private final String newline;
    private final List<Route> routes = new ArrayList<>();
    private final Draft original;

    StoryCompose(Path source, List<String> layout) throws Exception {
        pack = StoryDiff.Pack.open(source);
        checkLayout(pack.bundle(), layout);
        String raw;
        try (var in = pack.source().open(pack.bundle().manifest().chapter())) {
            raw = new String(in.readAllBytes(), UTF_8);
        }
        newline = raw.contains("\r\n") ? "\r\n" : "\n";
        chapter = raw.replace(newline, "\n");
        require(!chapter.contains("\r") && (!newline.equals("\r\n") || raw.equals(chapter.replace("\n", newline))),
            "Mixed line endings");
        var hash = MessageDigest.getInstance("SHA-256");
        hash.update(raw.getBytes(UTF_8));
        hash.update((byte) 0);
        String stamp = "source=" + HexFormat.of().formatHex(hash.digest(String.join("\n", layout).getBytes(UTF_8)));
        var blocks = new LinkedHashMap<String, List<String>>();
        var lines = chapter.lines().toList();
        for (String line : layout) {
            if (!line.isBlank() && !line.stripLeading().startsWith("#")) {
                routes.add(extract(line.strip().split("\\s+"), lines, blocks));
            }
        }
        original = new Draft(stamp, blocks);
    }

    private static void require(boolean ok, String problem) {
        if (!ok) {
            throw new IllegalArgumentException(problem);
        }
    }

    private static void checkLayout(StoryContentBundle bundle, List<String> layout) {
        var conflicts = StorySegments.compare(StoryIndex.from(bundle), layout);
        require(conflicts.isEmpty(), String.join("\n", conflicts));
    }

    // Only touch contiguous, numbered, unescaped key=value blocks. A byte-for-byte
    // reconstruction below rejects comments, gaps or unusual formatting inside a block.
    private Route extract(String[] spec, List<String> lines, Map<String, List<String>> blocks) {
        String key = spec[0];
        String prefix = "map." + key.replace("/", ".event.") + ".";
        String group = prefix + "action.";
        var fields = lines.stream().filter(s -> s.startsWith(group)).toList();
        var steps = new ArrayList<String>();
        int cursor = 0;
        while (cursor < fields.size()) {
            String start = group + (steps.size() + 1) + ".";
            require(fields.get(cursor).startsWith(start + "type="), key + " expected " + start + "type");
            var step = new StringBuilder();
            while (cursor < fields.size() && fields.get(cursor).startsWith(start)) {
                String value = fields.get(cursor++).substring(start.length());
                require(!value.contains("\\") && value.matches("[A-Za-z0-9_.-]+=.*"), start + value);
                step.append(value).append('\n');
            }
            steps.add(step.toString());
        }
        var refs = new ArrayList<Ref>();
        int pos = 0;
        for (int i = 1; i < spec.length; i++) {
            String[] pair = spec[i].split("=");
            String id = pair[0].equals("-") ? key + "#" + i : pair[0];
            int end = pos + Integer.parseInt(pair[1]);
            require(end <= steps.size(), key + " missing raw actions for " + id);
            var block = List.copyOf(steps.subList(pos, end));
            var previous = blocks.putIfAbsent(id, block);
            require(previous == null || previous.equals(block), key + "#" + (pos + 1) + " raw conflict @" + id);
            refs.add(new Ref(pair[0], id));
            pos = end;
        }
        String raw = numbered(prefix, steps);
        int at = chapter.indexOf(raw);
        require(pos == steps.size() && at >= 0 && (at == 0 || chapter.charAt(at - 1) == '\n')
            && chapter.lastIndexOf(raw) == at, key + " needs one canonical contiguous action block");
        return new Route(key, prefix, raw, refs);
    }

    private static String numbered(String prefix, List<String> steps) {
        var text = new StringBuilder(prefix).append("actions=").append(steps.size()).append('\n');
        int n = 0;
        for (String step : steps) {
            n++;
            for (String field : step.lines().toList()) {
                text.append(prefix).append("action.").append(n).append('.').append(field).append('\n');
            }
        }
        return text.toString();
    }

    String draft() {
        return original.render();
    }

    private Draft parse(String data) {
        var lines = data.lines().toList();
        require(!lines.isEmpty() && lines.getFirst().equals(original.stamp()), "Stale chapter or layout");
        Map<String, List<String>> blocks = new LinkedHashMap<>();
        List<String> steps = null;
        var names = new java.util.HashSet<String>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            String where = "draft line " + (i + 1) + ": ";
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("@")) {
                String id = line.substring(1);
                steps = new ArrayList<>();
                require(original.blocks().containsKey(id) && blocks.putIfAbsent(id, steps) == null,
                    where + "unknown or duplicate " + line);
                continue;
            }
            require(steps != null && !line.contains("\\") && line.matches("[A-Za-z0-9_.-]+=.*"),
                where + "expected literal field=value inside segment");
            String name = line.substring(0, line.indexOf('='));
            if (name.equals("type")) {
                steps.add("");
                names.clear();
            }
            require(!steps.isEmpty() && names.add(name), where + "missing type or duplicate " + name);
            int last = steps.size() - 1;
            steps.set(last, steps.get(last) + line + "\n");
        }
        for (String id : original.blocks().keySet()) {
            require(blocks.containsKey(id) && !blocks.get(id).isEmpty(), "Missing or empty @" + id);
        }
        return new Draft(original.stamp(), blocks);
    }

    private void checkReferences(String key) throws IOException {
        // Use the runtime's parsed scope: ContentLoader strips both sides of the colon.
        for (var rule : pack.bundle().chapter().environment().rules()) {
            if (rule.fromAction() > 1 && key.equals(rule.mapId() + "/" + rule.eventId())) {
                throw new IllegalArgumentException(key + " review environment.rule." + rule.id()
                    + ".fromAction=" + rule.fromAction());
            }
        }
        for (String cue : StoryBindings.pairs(pack).keySet()) {
            require(!cue.startsWith(key + "#"), "Review dialoguePair " + cue);
        }
    }

    // The historical C3-D fixture is not a dependency of the active pack.
    private static List<String> review(StoryIndex before, StoryIndex after) throws IOException {
        var oldLines = StoryBindings.lines(before);
        var newLines = StoryBindings.lines(after);
        var affected = new ArrayList<String>();
        try (var in = Objects.requireNonNull(StoryCompose.class.getResourceAsStream("/c3-d/bindings.csv"))) {
            for (String row : new String(in.readAllBytes(), UTF_8).lines().toList()) {
                var fields = row.split(",");
                for (int i = 3; i < fields.length; i++) {
                    String key = fields[0] + "/" + fields[1] + "#" + fields[i];
                    if (!Objects.equals(oldLines.get(key), newLines.get(key))) {
                        affected.add("REVIEW c3-d " + key);
                    }
                }
            }
        }
        return affected;
    }

    Path expand(String edited, Path temp) throws IOException {
        return expand(edited, temp, null);
    }

    Path expand(String edited, Path temp, Path repository) throws IOException {
        var draft = parse(edited);
        var layout = new ArrayList<String>();
        String result = chapter;
        for (var route : routes) {
            var steps = new ArrayList<String>();
            var line = new StringBuilder(route.key());
            for (var ref : route.refs()) {
                var block = draft.blocks().get(ref.id());
                steps.addAll(block);
                line.append(' ').append(ref.label()).append('=').append(block.size());
            }
            layout.add(line.toString());
            String replacement = numbered(route.prefix(), steps);
            if (!replacement.equals(route.original())) {
                checkReferences(route.key());
                result = result.replace(route.original(), replacement);
            }
        }
        var manifest = pack.bundle().manifest();
        byte[] bytes = result.replace("\n", newline).getBytes(UTF_8);
        StoryContentBundle.Source candidate = name -> name.equals(manifest.chapter())
            ? new ByteArrayInputStream(bytes) : pack.source().open(name);
        var loaded = StoryContentBundle.load(candidate);
        checkLayout(loaded, layout);
        var before = StoryIndex.from(pack.bundle());
        var after = StoryIndex.from(loaded);
        var review = review(before, after);
        var references = new StoryReferences(before, after).report(repository);

        // Validate first. Never reuse an output path or write to an input file.
        Path output = Files.createTempDirectory(temp, "story-compose-");
        for (String name : manifest.files()) {
            Path file = output.resolve("pack").resolve(name);
            Files.createDirectories(file.getParent());
            try (var input = candidate.open(name)) {
                Files.copy(input, file);
            }
        }
        Files.writeString(output.resolve("result.segments"), String.join("\n", layout) + "\n");
        Files.writeString(output.resolve("review.txt"), String.join("\n", review));
        Files.writeString(output.resolve("references.txt"), String.join("\n", references));
        return output;
    }

    static Path execute(String[] args, Path temp) throws Exception {
        boolean extract = args.length > 0 && args[0].equals("--extract");
        int count = extract ? 2 : 3;
        require((args.length == count || args.length == count + 1)
            && (extract || args[0].equals("--expand")), "Expected --extract layout [pack] or --expand layout draft [pack]");
        var editor = new StoryCompose(args.length == count ? null : Path.of(args[count]),
            Files.readAllLines(Path.of(args[1])));
        if (extract) {
            Path file = Files.createTempDirectory(temp, "story-compose-").resolve("draft.txt");
            Files.writeString(file, editor.draft());
            return file;
        } else {
            return editor.expand(Files.readString(Path.of(args[2])), temp, Path.of("."));
        }
    }

    public static void main(String[] args) throws Exception {
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        try {
            Path result = execute(args, Path.of(System.getProperty("java.io.tmpdir")));
            if (Files.isDirectory(result)) {
                Files.readAllLines(result.resolve("review.txt")).forEach(System.out::println);
                Files.readAllLines(result.resolve("references.txt")).forEach(System.out::println);
                System.out.println("OUTPUT=" + result);
            } else {
                System.out.println("DRAFT=" + result);
            }
        } finally {
            System.out.println("END " + Instant.now() + " elapsedMs=" + (System.nanoTime() - start) / 1_000_000);
        }
    }
}
