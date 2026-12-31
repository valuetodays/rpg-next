package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.Action;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Compares explicitly paired top-level action sequences within one loaded pack. */
final class StorySegments {
    private record Slice(String event, int start, List<Action> actions) {}

    private StorySegments() {}

    static List<String> compare(StoryIndex index, List<String> lines) {
        var events = new HashSet<String>();
        var groups = new LinkedHashMap<String, List<Slice>>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+");
            String key = parts[0];
            String where = "line " + (i + 1) + " " + key + ": ";
            var node = index.nodes().get(key);
            if (node == null || !events.add(key)) {
                throw new IllegalArgumentException(where + "unknown or duplicate event");
            }
            var actions = node.event().actions();
            var names = new HashSet<String>();
            int offset = 0;
            for (int j = 1; j < parts.length; j++) {
                String[] pair = parts[j].split("=", -1);
                if (pair.length != 2 || !pair[0].matches("[a-zA-Z0-9_]+|-")
                    || !pair[1].matches("[1-9][0-9]{0,8}")) {
                    throw new IllegalArgumentException(where + "expected segment=count, got " + parts[j]);
                }
                String name = pair[0];
                int count = Integer.parseInt(pair[1]);
                if (count > actions.size() - offset) {
                    throw new IllegalArgumentException(where + name + " exceeds " + actions.size() + " actions");
                }
                if (!name.equals("-")) {
                    if (!names.add(name)) {
                        throw new IllegalArgumentException(where + "duplicate segment " + name);
                    }
                    var group = groups.computeIfAbsent(name, ignored -> new ArrayList<>());
                    if (!group.isEmpty() && group.getFirst().actions().size() != count) {
                        throw new IllegalArgumentException(where + "inconsistent length for " + name);
                    }
                    group.add(new Slice(key, offset + 1, actions.subList(offset, offset + count)));
                }
                offset += count;
            }
            if (offset != actions.size() || names.isEmpty()) {
                throw new IllegalArgumentException(where + "need named segments and full coverage, got "
                    + offset + "/" + actions.size());
            }
        }
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("No shared segments");
        }
        var rows = new ArrayList<String>();
        groups.forEach((name, group) -> compareGroup(name, group, rows));
        return List.copyOf(rows);
    }

    private static void compareGroup(String name, List<Slice> group, List<String> rows) {
        if (group.size() < 2) {
            throw new IllegalArgumentException("Unpaired segment " + name + " in " + group.getFirst().event());
        }
        for (int i = 0; i < group.getFirst().actions().size(); i++) {
            Map<Action, List<String>> variants = new LinkedHashMap<>();
            for (var slice : group) {
                var action = slice.actions().get(i);
                variants.computeIfAbsent(action, ignored -> new ArrayList<>())
                    .add(slice.event() + "#" + (slice.start() + i));
            }
            if (variants.size() > 1) {
                String details = variants.entrySet().stream()
                    .map(e -> String.join(", ", e.getValue()) + " " + e.getKey())
                    .collect(Collectors.joining(" | "));
                rows.add("SEGMENT " + name + "#" + (i + 1) + " " + details);
            }
        }
    }
}
