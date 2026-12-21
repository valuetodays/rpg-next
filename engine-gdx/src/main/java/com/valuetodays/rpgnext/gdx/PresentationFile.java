package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonValue;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import static com.valuetodays.rpgnext.gdx.ClassifiedRuleFiles.*;

/** Optional independent presentation data. Only translates shape; the existing art parsers validate semantics. */
final class PresentationFile {
    private PresentationFile() {}

    static Map<String, String> load(String path, StoryContentBundle.Source source) throws IOException {
        var root = readJson(path, source);
        version(root, "effects", "skills", "audio", "battleActors", "staticImages", "characterArt", "itemIcons", "skillIcons", "storyItemIcons", "mapProps", "sceneEffects");
        var result = new LinkedHashMap<String, String>();
        if (root.has("effects")) {
            var effects = require(root, "effects");
            object(effects);
            var ids = new ArrayList<String>();
            for (var entry : effects) {
                String key = id(entry.name);
                ids.add(key);
                object(entry, "image", "size", "strip", "drawSize");
                String prefix = "battleEffect." + key + ".";
                result.put(prefix + "image", text(require(entry, "image")));
                result.put(prefix + "size", numbers(require(entry, "size"), 2));
                result.put(prefix + "strip", numbers(require(entry, "strip"), 5));
                result.put(prefix + "drawSize", numbers(require(entry, "drawSize"), 2));
            }
            if (!ids.isEmpty()) {
                result.put("battleEffects", String.join(",", ids));
            }
        }
        if (root.has("skills")) {
            var skills = require(root, "skills");
            object(skills);
            for (var entry : skills) {
                String prefix = "battleSkill." + id(entry.name) + ".";
                object(entry, "windupMs", "travelMs", "recoveryMs", "motion", "cue",
                    "windupEffect", "travelEffect", "impactEffect");
                for (String key : java.util.List.of("windupMs", "travelMs", "recoveryMs")) {
                    result.put(prefix + key, integer(require(entry, key)));
                }
                for (String key : java.util.List.of("motion", "cue")) {
                    result.put(prefix + key, text(require(entry, key)));
                }
                for (String key : java.util.List.of("windupEffect", "travelEffect", "impactEffect")) {
                    if (entry.has(key)) {
                        result.put(prefix + key, text(require(entry, key)));
                    }
                }
            }
        }
        if (root.has("battleActors")) {
            var actors = require(root, "battleActors");
            object(actors);
            for (var actor : actors) {
                object(actor);
                if (actor.size == 0) {
                    throw new IllegalArgumentException("Empty battle actor: " + actor.name);
                }
                for (var entry : actor) {
                    String prefix = "battleActor." + id(actor.name) + "."
                        + BattleActorAssets.Action.valueOf(entry.name).name() + ".";
                    object(entry, "image", "size", "frames", "drawSize", "anchor", "loop");
                    result.put(prefix + "image", text(require(entry, "image")));
                    result.put(prefix + "size", numbers(require(entry, "size"), 2));
                    result.put(prefix + "drawSize", numbers(require(entry, "drawSize"), 2));
                    result.put(prefix + "anchor", numbers(require(entry, "anchor"), 2));
                    var loop = require(entry, "loop");
                    if (!loop.isBoolean()) {
                        throw new IllegalArgumentException("Expected battle actor loop boolean");
                    }
                    result.put(prefix + "loop", Boolean.toString(loop.asBoolean()));
                    var frames = array(require(entry, "frames"));
                    if (frames.isEmpty() || frames.size() > 64) {
                        throw new IllegalArgumentException("Invalid battle actor frame count");
                    }
                    result.put(prefix + "frames", String.join(";", frames.stream()
                        .map(frame -> numbers(frame, 5)).toList()));
                }
            }
        }
        if (root.has("staticImages")) {
            var entries = require(root, "staticImages");
            object(entries);
            var ids = new ArrayList<String>();
            for (var entry : entries) {
                String key = id(entry.name);
                ids.add(key);
                String prefix = "staticImage." + key + ".";
                object(entry, "image", "size", "region", "drawSize", "anchor", "sampling");
                result.put(prefix + "image", text(require(entry, "image")));
                result.put(prefix + "size", numbers(require(entry, "size"), 2));
                result.put(prefix + "region", numbers(require(entry, "region"), 4));
                result.put(prefix + "drawSize", numbers(require(entry, "drawSize"), 2));
                result.put(prefix + "anchor", numbers(require(entry, "anchor"), 2));
                if (entry.has("sampling")) {
                    result.put(prefix + "sampling", text(require(entry, "sampling")));
                }
            }
            if (!ids.isEmpty()) {
                result.put("staticImages", String.join(",", ids));
            }
        }
        for (String group : java.util.List.of("itemIcons", "skillIcons", "storyItemIcons")) {
            if (!root.has(group)) {
                continue;
            }
            var entries = require(root, group);
            object(entries);
            String prefix = group.substring(0, group.length() - 1) + ".";
            for (var entry : entries) {
                result.put(prefix + id(entry.name), text(entry));
            }
        }
        if (root.has("mapProps")) {
            var maps = require(root, "mapProps");
            object(maps);
            for (var map : maps) {
                object(map);
                for (var entry : map) {
                    object(entry, "image", "tile", "offset", "layer", "visibleWhen");
                    String prefix = "mapProp." + id(map.name) + "." + id(entry.name) + ".";
                    result.put(prefix + "image", text(require(entry, "image")));
                    result.put(prefix + "tile", numbers(require(entry, "tile"), 2));
                    result.put(prefix + "offset", numbers(require(entry, "offset"), 2));
                    result.put(prefix + "layer", text(require(entry, "layer")));
                    if (entry.has("visibleWhen")) {
                        var condition = require(entry, "visibleWhen");
                        object(condition, "flag", "expected");
                        result.put(prefix + "flag", text(require(condition, "flag")));
                        result.put(prefix + "expected", booleanValue(require(condition, "expected")));
                    }
                }
            }
        }
        if (root.has("sceneEffects")) {
            var effects = require(root, "sceneEffects");
            object(effects);
            for (var entry : effects) {
                object(entry, "frames", "loop", "layer", "offset");
                String prefix = "sceneEffect." + id(entry.name) + ".";
                var frames = array(require(entry, "frames"));
                if (frames.isEmpty() || frames.size() > 64) {
                    throw new IllegalArgumentException("Invalid scene effect frame count");
                }
                var rows = new ArrayList<String>();
                for (var frame : frames) {
                    object(frame, "image", "ms");
                    rows.add(id(text(require(frame, "image"))) + ":" + integer(require(frame, "ms")));
                }
                result.put(prefix + "frames", String.join(";", rows));
                result.put(prefix + "loop", booleanValue(require(entry, "loop")));
                result.put(prefix + "layer", text(require(entry, "layer")));
                result.put(prefix + "offset", numbers(require(entry, "offset"), 2));
            }
        }
        if (root.has("characterArt")) {
            var actors = require(root, "characterArt");
            object(actors);
            var ids = new ArrayList<String>();
            for (var actor : actors) {
                String key = id(actor.name);
                ids.add(key);
                String prefix = "characterArt." + key + ".";
                object(actor, "portraits", "illustration");
                if (actor.has("portraits")) {
                    var portraits = require(actor, "portraits");
                    object(portraits);
                    if (portraits.size == 0) {
                        throw new IllegalArgumentException("Empty character portraits: " + key);
                    }
                    for (var expression : portraits) {
                        result.put(prefix + "portrait." + id(expression.name), text(expression));
                    }
                }
                if (actor.has("illustration")) {
                    result.put(prefix + "illustration", text(require(actor, "illustration")));
                }
            }
            if (!ids.isEmpty()) {
                result.put("characterArt", String.join(",", ids));
            }
        }
        if (root.has("audio")) {
            var audio = require(root, "audio");
            object(audio, "tracks", "cues", "skills", "scenes", "rain", "music", "ambience");
            if (audio.has("rain")) {
                result.put("audio.rain", text(require(audio, "rain")));
            }
            for (String group : java.util.List.of("tracks", "cues", "skills", "scenes", "music", "ambience")) {
                if (!audio.has(group)) {
                    continue;
                }
                var entries = require(audio, group);
                object(entries);
                String prefix = "audio." + (group.equals("music") || group.equals("ambience")
                    ? group : group.substring(0, group.length() - 1)) + ".";
                for (var entry : entries) {
                    result.put(prefix + id(entry.name), text(entry));
                }
            }
        }
        return Map.copyOf(result);
    }

    static boolean isPresentationKey(String key) {
        return key.equals("battleEffects") || key.startsWith("battleEffect.")
            || key.startsWith("battleSkill.") || key.startsWith("audio.") || key.startsWith("battleActor.")
            || key.equals("staticImages") || key.startsWith("staticImage.")
            || key.equals("characterArt") || key.startsWith("characterArt.")
            || key.startsWith("itemIcon.") || key.startsWith("skillIcon.")
            || key.startsWith("storyItemIcon.") || key.startsWith("mapProp.") || key.startsWith("sceneEffect.");
    }

    private static String booleanValue(JsonValue value) {
        if (!value.isBoolean()) {
            throw new IllegalArgumentException("Expected presentation boolean");
        }
        return Boolean.toString(value.asBoolean());
    }

    private static String numbers(JsonValue value, int count) {
        var elements = array(value);
        if (elements.size() != count) {
            throw new IllegalArgumentException("Incorrect presentation array length");
        }
        return String.join(",", elements.stream().map(ClassifiedRuleFiles::integer).toList());
    }
}
