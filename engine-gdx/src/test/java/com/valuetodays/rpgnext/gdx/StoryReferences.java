package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.Action;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Offline review only. Action numbers are one-based. Never guess a new binding. */
final class StoryReferences {
    private static final Pattern FIELD = Pattern.compile("map\\.([^.]+)\\.event\\.([^.]+)\\.action\\.(\\d+)\\..+=.*");
    private final TreeMap<String, Change> changes = new TreeMap<>();

    record Change(List<Action> oldSteps, List<Action> newSteps) {
        String impact(int step) {
            if (step < 1 || step > oldSteps.size()) {
                return "UNRESOLVED";
            }
            Action old = oldSteps.get(step - 1);
            int next = newSteps.indexOf(old);
            if (next < 0) {
                return "EDITED_OR_REMOVED";
            }
            if (Collections.frequency(oldSteps, old) > 1 || newSteps.lastIndexOf(old) != next) {
                return "AMBIGUOUS";
            }
            return next + 1 == step ? null : "MOVED candidate=" + (next + 1);
        }
    }

    StoryReferences(StoryIndex before, StoryIndex after) {
        before.nodes().forEach((key, node) -> {
            var change = new Change(node.event().actions(), after.nodes().get(key).event().actions());
            if (!change.oldSteps().equals(change.newSteps())) {
                changes.put(key, change);
            }
        });
    }

    private void check(List<String> report, String source, String key, String number) {
        Change change = changes.get(key);
        if (change != null) {
            String impact = change.impact(Integer.parseInt(number));
            if (impact != null) {
                report.add("REVIEW " + source + " " + key + "#" + number + " " + impact);
            }
        }
    }

    private void resource(List<String> report, String name) throws IOException {
        try (var in = Objects.requireNonNull(getClass().getResourceAsStream("/" + name), name)) {
            int n = 0;
            for (String row : new String(in.readAllBytes(), UTF_8).lines().toList()) {
                String source = name + ":" + (++n);
                if (row.isBlank() || row.stripLeading().startsWith("#")) {
                    continue;
                }
                var field = FIELD.matcher(row);
                if (field.matches()) {
                    check(report, source, field.group(1) + "/" + field.group(2), field.group(3));
                } else if (row.startsWith("dialoguePair.")) {
                    var parts = row.split("=", 2);
                    var key = parts[0].split("\\.", 3);
                    for (String block : parts[1].split(";")) {
                        for (String step : block.split(":", 2)[1].split(",")) {
                            check(report, source, key[1] + "/" + key[2], step);
                        }
                    }
                } else if (name.endsWith(".csv")) {
                    var parts = row.split(",");
                    for (int i = 3; i < parts.length; i++) {
                        check(report, source, parts[0] + "/" + parts[1], parts[i]);
                    }
                } else if (!row.contains(".object.")) {
                    report.add("UNPARSED " + source);
                }
            }
        }
    }

    List<String> report(Path repository) throws IOException {
        var report = new ArrayList<String>();
        if (changes.isEmpty()) {
            return report;
        }
        changes.forEach((key, delta) -> {
            report.add("EVENT " + key + " " + delta.oldSteps().size() + " -> " + delta.newSteps().size());
            for (int i = 1; i <= delta.oldSteps().size(); i++) {
                String impact = delta.impact(i);
                if (impact != null) {
                    report.add("STEP " + key + "#" + i + " " + impact);
                }
            }
        });
        for (String name : List.of("playtest/highlights.properties", "playtest/wording.properties",
                "playtest/dialogue.properties",
                "b5a/chapter-extra.properties", "c3-d/bindings.csv")) {
            resource(report, name);
        }
        if (repository != null) {
            for (String directory : List.of("engine-gdx/src/test", "engine-core/src/test", "docs")) {
                scan(report, repository, directory);
            }
        } else {
            report.add("SKIPPED source scan");
        }
        report.add("MANUAL check computed IDs, aliases, translated text and external scripts");
        return report;
    }

    // Literal occurrences are leads, not proof of a reference. Include text-only notes and tests.
    private void scan(List<String> out, Path root, String directory) throws IOException {
        Path base = root.resolve(directory);
        if (!Files.isDirectory(base)) {
            out.add("SKIPPED " + directory);
            return;
        }
        var tokens = new java.util.LinkedHashSet<String>();
        changes.forEach((key, change) -> {
            tokens.add(key.substring(key.indexOf('/') + 1));
            for (int i = 0; i < change.oldSteps().size(); i++) {
                if (change.oldSteps().get(i) instanceof Say line && line.text().length() >= 8
                        && change.impact(i + 1) != null) {
                    tokens.add(line.text());
                }
            }
        });
        try (var paths = Files.walk(base)) {
            for (Path file : paths.filter(p -> p.toString().matches(".*\\.(java|story|md)$"))
                    .filter(p -> Files.isRegularFile(p, java.nio.file.LinkOption.NOFOLLOW_LINKS)).sorted().toList()) {
                int line = 0;
                for (String row : Files.readAllLines(file)) {
                    line++;
                    for (String token : tokens) {
                        if (row.contains(token)) {
                            out.add("POSSIBLE " + root.relativize(file).toString().replace('\\', '/') + ":" + line);
                            break;
                        }
                    }
                }
            }
        }
    }
}
