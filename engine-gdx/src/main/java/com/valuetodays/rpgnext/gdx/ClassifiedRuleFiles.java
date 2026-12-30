package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** Transport adapter only; all gameplay/reference validation remains in ContentLoader. */
final class ClassifiedRuleFiles {
    static final List<String> CATEGORIES = List.of("skills", "growth", "items", "encounters");
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final List<String> STATS = List.of("hp", "mp", "attack", "defense", "speed");
    private final Map<String, String> values = new LinkedHashMap<>();

    private ClassifiedRuleFiles() {}

    static Map<String, String> load(Map<String, String> paths, StoryContentBundle.Source source) throws IOException {
        if (!paths.keySet().equals(Set.copyOf(CATEGORIES))) {
            throw new IllegalArgumentException("Incomplete classified rule files");
        }
        var reader = new ClassifiedRuleFiles();
        for (String category : CATEGORIES) {
            var root = readJson(paths.get(category), source);
            switch (category) {
                case "skills" -> reader.skills(root);
                case "growth" -> reader.growth(root);
                case "items" -> reader.items(root);
                case "encounters" -> {
                    try {
                        reader.encounters(root);
                    } catch (IllegalArgumentException invalid) {
                        throw new IllegalArgumentException(paths.get(category) + ": " + invalid.getMessage(), invalid);
                    }
                }
                default -> throw new IllegalArgumentException("Unknown rule category");
            }
        }
        return Map.copyOf(reader.values);
    }

    static JsonValue readJson(String path, StoryContentBundle.Source source) throws IOException {
        byte[] bytes;
        try (var input = source.open(path)) {
            bytes = input.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length > MAX_BYTES) {
            throw new IOException("JSON file too large: " + path);
        }
        var decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT);
        return new JsonReader().parse(decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString());
    }

    private void put(String key, String value) {
        if (values.putIfAbsent(key, value) != null) {
            throw new IllegalArgumentException("Duplicate rule key: " + key);
        }
    }

    /** Reject duplicate and unknown members before traversing any object. */
    static void object(JsonValue value, String... allowed) {
        if (value == null || !value.isObject()) {
            throw new IllegalArgumentException("Expected JSON object");
        }
        var names = new HashSet<String>();
        for (var child : value) {
            if (child.name == null || !names.add(child.name)
                || allowed.length > 0 && !List.of(allowed).contains(child.name)) {
                throw new IllegalArgumentException("Duplicate or unknown JSON field: " + child.name);
            }
        }
    }

    static JsonValue require(JsonValue object, String key) {
        var value = object.get(key);
        if (value == null || value.isNull()) {
            throw new IllegalArgumentException("Missing JSON field: " + key);
        }
        return value;
    }

    static List<JsonValue> array(JsonValue value) {
        if (value == null || !value.isArray()) {
            throw new IllegalArgumentException("Expected JSON array");
        }
        var result = new ArrayList<JsonValue>();
        for (var element : value) {
            result.add(element);
        }
        return result;
    }

    static String text(JsonValue value) {
        if (!value.isString() || value.asString().isBlank() || !value.asString().equals(value.asString().strip())
            || value.asString().codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Expected nonblank single-line JSON string");
        }
        return value.asString();
    }

    private static String id(JsonValue value) {
        return id(text(value));
    }

    static String id(String value) {
        if (!value.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid rule ID: " + value);
        }
        return value;
    }

    static String integer(JsonValue value) {
        if (!value.isLong()) {
            throw new IllegalArgumentException("Expected JSON integer");
        }
        return Long.toString(value.asLong());
    }

    private static String bool(JsonValue value) {
        if (!value.isBoolean()) {
            throw new IllegalArgumentException("Expected JSON boolean");
        }
        return Boolean.toString(value.asBoolean());
    }

    private static String ids(JsonValue value) {
        var ids = array(value).stream().map(ClassifiedRuleFiles::id).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Duplicate rule IDs");
        }
        return String.join(",", ids);
    }

    private static String quantities(JsonValue value) {
        object(value);
        var pairs = new ArrayList<String>();
        for (var child : value) {
            pairs.add(id(child.name) + ":" + integer(child));
        }
        return String.join(";", pairs);
    }

    private static <T> T at(String path, Supplier<T> read) {
        try {
            return read.get();
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException(path + ": " + invalid.getMessage(), invalid);
        }
    }

    private static void objectAt(String path, JsonValue value, String... allowed) {
        try {
            object(value, allowed);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException(path + " " + invalid.getMessage(), invalid);
        }
    }

    private void strings(JsonValue value, String prefix, String... keys) {
        for (String key : keys) {
            put(prefix + key, at(prefix + key, () -> text(require(value, key))));
        }
    }

    private void integers(JsonValue value, String prefix, String... keys) {
        for (String key : keys) {
            put(prefix + key, at(prefix + key, () -> integer(require(value, key))));
        }
    }

    private void optionalIntegers(JsonValue value, String prefix, String... keys) {
        for (String key : keys) {
            if (value.has(key)) {
                put(prefix + key, at(prefix + key, () -> integer(require(value, key))));
            }
        }
    }

    private void stats(JsonValue value, String prefix, boolean optional) {
        object(value, STATS.toArray(String[]::new));
        if (optional) {
            optionalIntegers(value, prefix, STATS.toArray(String[]::new));
        } else {
            integers(value, prefix, STATS.toArray(String[]::new));
        }
    }

    static void version(JsonValue root, String... fields) {
        var keys = new ArrayList<>(List.of(fields));
        keys.add("format");
        object(root, keys.toArray(String[]::new));
        if (!"1".equals(integer(require(root, "format")))) {
            throw new IllegalArgumentException("Unsupported classified rule format");
        }
    }

    private List<JsonValue> entries(JsonValue value, String key) {
        var list = at(key, () -> array(value));
        var ids = new ArrayList<String>();
        var seen = new HashSet<String>();
        for (var entry : list) {
            String path = key + "[" + ids.size() + "]";
            objectAt(path, entry);
            String name = at(path + ".id", () -> id(require(entry, "id")));
            if (!seen.add(name)) {
                throw new IllegalArgumentException(path + ".id: Duplicate IDs: " + key + " (" + name + ")");
            }
            ids.add(name);
        }
        put(key, String.join(",", ids));
        return list;
    }

    private void skills(JsonValue root) {
        version(root, "skills");
        for (var skill : entries(require(root, "skills"), "skills")) {
            object(skill, "id", "name", "mp", "effect", "power", "target", "turns",
                "attackPercent", "defensePercent", "speedPercent");
            String p = "skill." + id(require(skill, "id")) + ".";
            strings(skill, p, "name", "effect");
            integers(skill, p, "mp", "power");
            if (skill.has("target")) {
                strings(skill, p, "target");
            }
            optionalIntegers(skill, p, "turns", "attackPercent", "defensePercent", "speedPercent");
        }
    }

    private void levels(JsonValue value, String prefix) {
        var levels = array(value);
        put(prefix + "levels", Integer.toString(levels.size()));
        for (int i = 0; i < levels.size(); i++) {
            var level = levels.get(i);
            object(level, "xp", "hp", "mp", "attack", "defense", "speed", "learn");
            String p = prefix + "level." + (i + 1) + ".";
            integers(level, p, "xp", "hp", "mp", "attack", "defense", "speed");
            put(p + "learn", ids(require(level, "learn")));
        }
    }

    private void growth(JsonValue root) {
        version(root, "hero", "companions");
        var hero = require(root, "hero");
        object(hero, "id", "levels");
        put("hero.id", id(require(hero, "id")));
        levels(require(hero, "levels"), "hero.");
        for (var companion : entries(require(root, "companions"), "companions")) {
            object(companion, "id", "name", "controlled", "startLevel", "flag", "levels");
            String p = "companion." + id(require(companion, "id")) + ".";
            strings(companion, p, "name", "flag");
            put(p + "controlled", bool(require(companion, "controlled")));
            integers(companion, p, "startLevel");
            levels(require(companion, "levels"), p);
        }
    }

    private void items(JsonValue root) {
        version(root, "items", "initial", "shops");
        for (var item : entries(require(root, "items"), "items")) {
            String p = "item." + id(require(item, "id")) + ".";
            String type = text(require(item, "type"));
            strings(item, p, "name", "type");
            switch (type) {
                case "MEDICINE" -> {
                    object(item, "id", "name", "type", "hp", "mp", "curePoison", "permanent");
                    integers(item, p, "hp", "mp");
                    put(p + "curePoison", bool(require(item, "curePoison")));
                    stats(require(item, "permanent"), p + "permanent.", false);
                }
                case "EQUIPMENT" -> {
                    object(item, "id", "name", "type", "slot", "allowed", "bonus", "percent");
                    strings(item, p, "slot");
                    put(p + "allowed", ids(require(item, "allowed")));
                    stats(require(item, "bonus"), p + "bonus.", false);
                    if (item.has("percent")) {
                        stats(require(item, "percent"), p + "percent.", true);
                    }
                }
                case "GOODS" -> {
                    object(item, "id", "name", "type", "quest");
                    put(p + "quest", bool(require(item, "quest")));
                }
                default -> throw new IllegalArgumentException("Unknown item type: " + type);
            }
        }
        put("inventory.initial", quantities(require(root, "initial")));
        for (var shop : entries(require(root, "shops"), "shops")) {
            object(shop, "id", "name", "prices");
            String p = "shop." + id(require(shop, "id")) + ".";
            strings(shop, p, "name");
            var prices = require(shop, "prices");
            object(prices);
            var ids = new ArrayList<String>();
            for (var price : prices) {
                String item = id(price.name);
                ids.add(item);
                object(price, "buy", "sell");
                integers(price, p + item + ".", "buy", "sell");
            }
            put(p + "items", String.join(",", ids));
        }
    }

    private void encounters(JsonValue root) {
        version(root, "encounters");
        for (var encounter : entries(require(root, "encounters"), "encounters")) {
            String p = "encounter." + id(require(encounter, "id")) + ".";
            objectAt(p, encounter, "id", "name", "experience", "silver", "escapeChance", "drops", "enemies", "phases");
            strings(encounter, p, "name");
            integers(encounter, p, "experience", "silver");
            optionalIntegers(encounter, p, "escapeChance");
            put(p + "drops", quantities(require(encounter, "drops")));
            enemies(encounter, p);
            if (encounter.has("phases")) {
                for (var phase : entries(at(p + "phases", () -> require(encounter, "phases")), p + "phases")) {
                    String key = p + "phase." + id(require(phase, "id")) + ".";
                    objectAt(key, phase, "id", "trigger", "target", "percent", "restoreHp", "restoreMp", "cleanse", "message", "enemies");
                    strings(phase, key, "trigger");
                    if (phase.has("target")) {
                        put(key + "target", at(key + "target", () -> id(require(phase, "target"))));
                    }
                    optionalIntegers(phase, key, "percent", "restoreHp", "restoreMp");
                    if (phase.has("cleanse")) {
                        strings(phase, key, "cleanse");
                    }
                    if (phase.has("message")) {
                        strings(phase, key, "message");
                    }
                    enemies(phase, key);
                }
            }
        }
    }

    private void enemies(JsonValue encounter, String p) {
        for (var enemy : entries(at(p + "enemies", () -> require(encounter, "enemies")), p + "enemies")) {
            String e = p + "enemy." + id(require(enemy, "id")) + ".";
            objectAt(e, enemy, "id", "name", "hp", "mp", "attack", "defense", "speed", "skills", "aiTarget");
            strings(enemy, e, "name");
            integers(enemy, e, "hp", "mp", "attack", "defense", "speed");
            if (enemy.has("skills")) {
                put(e + "skills", at(e + "skills", () -> ids(require(enemy, "skills"))));
            }
            if (enemy.has("aiTarget")) {
                strings(enemy, e, "aiTarget");
            }
        }
    }
}
