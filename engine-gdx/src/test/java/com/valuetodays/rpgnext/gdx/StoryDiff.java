package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Read-only content comparison. A file delta alone says nothing about save compatibility. */
public final class StoryDiff {
    record Pack(StoryContentBundle bundle, StoryContentBundle.Source source) {
        static Pack open(Path root) throws IOException {
            var source = root == null ? StoryContentBundle.bundled(StoryDiff.class.getClassLoader())
                : StoryContentBundle.directory(root);
            return new Pack(StoryContentBundle.load(source), source);
        }

        Properties properties(String file) throws IOException {
            var data = new Properties();
            try (var in = new InputStreamReader(source.open(file), StandardCharsets.UTF_8)) {
                data.load(in);
            }
            return data;
        }
    }

    static Set<String> persisted(StoryIndex index) {
        var keys = new TreeSet<String>();
        for (var node : index.nodes().values()) {
            var e = node.event();
            if (e.repeat() != Repeat.REPEATABLE) {
                keys.add(e.repeat() + " " + node.key());
            }
            for (var action : e.actions()) {
                EventDefinition.writtenFlags(action).forEach(f -> keys.add("FLAG " + f));
            }
        }
        return keys;
    }

    private static void sets(List<String> out, String kind, Set<String> a, Set<String> b) {
        var lost = new TreeSet<>(a);
        lost.removeAll(b);
        var gained = new TreeSet<>(b);
        gained.removeAll(a);
        lost.forEach(k -> out.add(kind + "- " + k));
        gained.forEach(k -> out.add(kind + "+ " + k));
    }

    static List<String> events(StoryIndex a, StoryIndex b) {
        var out = new ArrayList<String>();
        var left = a.nodes();
        var right = b.nodes();
        sets(out, "EVENT", left.keySet(), right.keySet());
        sets(out, "PERSIST", persisted(a), persisted(b));
        var common = left.keySet().stream().filter(right::containsKey).toList();
        var next = right.keySet().stream().filter(left::containsKey).toList();
        for (int i = 0; i < common.size(); i++) {
            var key = common.get(i);
            if (!key.equals(next.get(i))) {
                out.add("ORDER " + key + " -> " + next.get(i));
            }
            var x = left.get(key);
            var y = right.get(key);
            var e = x.event();
            var f = y.event();
            if (!e.conditions().equals(f.conditions())) {
                out.add("CONDITIONS " + key + " " + e.conditions() + " -> " + f.conditions());
            }
            if (!e.triggers().equals(f.triggers()) || e.eligibility() != f.eligibility()
                || e.repeat() != f.repeat() || e.priority() != f.priority()
                || e.lockScope() != f.lockScope() || e.taskHint() != f.taskHint()) {
                out.add("DISPATCH " + key);
            }
            if (!x.writes().equals(y.writes())) {
                out.add("WRITES " + key + " " + x.writes() + " -> " + y.writes());
            }
            var before = steps(x);
            var after = steps(y);
            for (var path : union(before.keySet(), after.keySet())) {
                var old = before.get(path);
                var now = after.get(path);
                if (!Objects.equals(old, now)) {
                    out.add((old instanceof Say || now instanceof Say ? "SAY " : "ACTION ")
                        + key + "#" + path + " " + old + " -> " + now);
                }
            }
        }
        return out;
    }

    private static Map<String, Action> steps(StoryIndex.Node node) {
        var result = new LinkedHashMap<String, Action>();
        node.steps().forEach(s -> result.put(s.path(), s.action()));
        return result;
    }

    private static Set<String> union(Collection<String> x, Collection<String> y) {
        var keys = new TreeSet<>(x);
        keys.addAll(y);
        return keys;
    }

    static List<String> variables(StoryContentBundle a, StoryContentBundle b) {
        var left = a.chapter().catalog().variables().definitions();
        var right = b.chapter().catalog().variables().definitions();
        var out = new ArrayList<String>();
        for (String id : union(left.keySet(), right.keySet())) {
            var old = left.get(id);
            var next = right.get(id);
            if (old == null) {
                out.add("VARIABLE+ " + id + " " + next);
            } else if (next == null) {
                out.add("VARIABLE- " + id + " old saves containing it will be rejected");
            } else {
                if (old.initial() != next.initial()) {
                    out.add("INITIAL " + id + " " + old.initial() + " -> " + next.initial());
                }
                if (old.min() != next.min() || old.max() != next.max()) {
                    out.add("RANGE " + id + " " + old + " -> " + next
                        + (next.min() > old.min() || next.max() < old.max() ? " check saved values" : ""));
                }
            }
        }
        return out;
    }

    static List<String> compare(Pack a, Pack b) throws IOException {
        var x = a.bundle().manifest();
        var y = b.bundle().manifest();
        var left = StoryIndex.from(a.bundle());
        var right = StoryIndex.from(b.bundle());
        var result = events(left, right);
        result.addAll(variables(a.bundle(), b.bundle()));
        for (var file : union(x.files(), y.files())) {
            if (!x.files().contains(file)) {
                result.add("FILE+ " + file);
            } else if (!y.files().contains(file)) {
                result.add("FILE- " + file);
            } else {
                try (var old = a.source().open(file); var now = b.source().open(file)) {
                    if (!Arrays.equals(old.readAllBytes(), now.readAllBytes())) {
                        result.add("FILE " + file);
                    }
                }
            }
        }
        var before = a.properties(x.chapter());
        var after = b.properties(y.chapter());
        for (var key : union(before.stringPropertyNames(), after.stringPropertyNames())) {
            if (!key.contains(".event.") && !key.endsWith(".events")
                && !Objects.equals(before.get(key), after.get(key))) {
                result.add("CHAPTER " + key);
            }
        }
        result.addAll(StoryBindings.compare(a, b, left, right));
        return List.copyOf(result);
    }

    static void clean(Path work) throws IOException {
        try (var files = Files.walk(work)) {
            for (var path : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        Path work = Files.createTempDirectory("story-diff-");
        try {
            if (args.length > 0 && args[0].equals("--segments")) {
                if (args.length < 2 || args.length > 3) {
                    throw new IllegalArgumentException("Expected --segments layout [pack]");
                }
                var pack = Pack.open(args.length == 3 ? Path.of(args[2]) : null);
                var rows = StorySegments.compare(StoryIndex.from(pack.bundle()), Files.readAllLines(Path.of(args[1])));
                rows.forEach(System.out::println);
                System.out.println("DIFF_ROWS=" + rows.size());
                return;
            }
            if (args.length > 2) {
                throw new IllegalArgumentException("Expected [target] or [base target]");
            }
            var a = Pack.open(args.length == 2 ? Path.of(args[0]) : null);
            Path target;
            if (args.length == 0) {
                target = work.resolve("candidate");
                StoryCleanup.candidate(target);
            } else {
                target = Path.of(args[args.length - 1]);
            }
            var b = Pack.open(target);
            System.out.println(a.bundle().manifest().revision() + " -> " + b.bundle().manifest().revision());
            var changes = compare(a, b);
            changes.forEach(System.out::println);
            if (args.length == 0) {
                StoryBindings.newlyBroken(StoryIndex.from(a.bundle()), StoryIndex.from(b.bundle())).forEach(k -> System.out.println("D_BINDING " + k));
            }
            System.out.println("DIFF_ROWS=" + changes.size());
        } finally {
            clean(work);
            System.out.println("END " + Instant.now() + " elapsed=" + (System.nanoTime() - start) / 1_000_000 + "ms");
        }
    }
}
