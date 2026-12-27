package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.Say;

/** Compare already validated cues, including silent drift to a different line by the same actor. */
final class StoryBindings {
    static Map<String, Say> lines(StoryIndex index) {
        var result = new TreeMap<String, Say>();
        for (var node : index.nodes().values()) {
            for (var step : node.steps()) {
                if (step.action() instanceof Say line) {
                    result.put(node.key() + "#" + step.path(), line);
                }
            }
        }
        return result;
    }

    static Set<String> newlyBroken(StoryIndex before, StoryIndex after) throws IOException {
        // D also depends on the C handoff rewrite. Existing differences from v22 are not new damage.
        var lost = orphans(after);
        lost.removeAll(orphans(before));
        return lost;
    }

    static Set<String> orphans(StoryIndex target) throws IOException {
        var lines = lines(target);
        var lost = new TreeSet<String>();
        try (var input = Objects.requireNonNull(StoryBindings.class.getResourceAsStream("/c3-d/bindings.csv"))) {
            for (var row : new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                var fields = row.split(",");
                for (int i = 3; i < fields.length; i++) {
                    String key = fields[0] + "/" + fields[1] + "#" + fields[i];
                    var line = lines.get(key);
                    if (line == null || line.portraitActor() != null && !fields[2].equals(line.portraitActor())) {
                        lost.add(key);
                    }
                }
            }
        }
        return lost;
    }

    static Map<String, String> pairs(StoryDiff.Pack pack) throws IOException {
        var data = pack.properties(pack.bundle().manifest().art());
        var pairs = new TreeMap<String, String>();
        for (var key : data.stringPropertyNames()) {
            if (!key.startsWith("dialoguePair.")) {
                continue;
            }
            String[] parts = key.split("\\.", 3);
            for (var block : data.getProperty(key).split(";")) {
                String[] fields = block.split(":");
                for (var number : fields[1].split(",")) {
                    String cue = parts[1] + "/" + parts[2] + "#" + Integer.parseInt(number);
                    if (pairs.putIfAbsent(cue, fields[0]) != null) {
                        throw new IllegalArgumentException("Duplicate pair " + cue);
                    }
                }
            }
        }
        return pairs;
    }

    static List<String> compare(StoryDiff.Pack a, StoryDiff.Pack b, StoryIndex left, StoryIndex right)
        throws IOException {
        var before = lines(left);
        var after = lines(right);
        var oldPairs = pairs(a);
        var newPairs = pairs(b);
        var keys = new TreeSet<>(before.keySet());
        keys.addAll(after.keySet());
        var out = new ArrayList<String>();
        for (var key : keys) {
            var x = before.get(key);
            var y = after.get(key);
            if (!Objects.equals(oldPairs.get(key), newPairs.get(key))) {
                out.add("PAIR " + key + " " + oldPairs.get(key) + " -> " + newPairs.get(key));
            }
            if (x != null && x.portraitActor() != null) {
                if (y == null || !x.portraitActor().equals(y.portraitActor()) || !x.speaker().equals(y.speaker())) {
                    out.add("IDENTITY " + key);
                } else if (!x.text().equals(y.text())) {
                    out.add("REVIEW_TEXT " + key);
                }
            } else if (y != null && y.portraitActor() != null) {
                out.add("IDENTITY+ " + key);
            }
        }
        return out;
    }
}
