package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.StoryJournal;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Optional map/scene presentation; all PNG regions share the static image owner. */
final class SceneArtPlan {
    enum Layer { BELOW_ACTORS, ABOVE_ACTORS, SCREEN }

    record Frame(String image, int millis) {
        Frame {
            if (millis < 20 || millis > 10000) {
                throw new IllegalArgumentException("Invalid scene effect frame duration");
            }
        }
    }

    record Clip(List<Frame> frames, boolean loop, Layer layer, int offsetX, int offsetY) {
        Clip {
            frames = List.copyOf(frames);
            if (frames.isEmpty() || frames.size() > 64
                || frames.stream().mapToInt(Frame::millis).sum() > 120000) {
                throw new IllegalArgumentException("Invalid scene effect clip");
            }
            checkOffset(offsetX, offsetY);
        }

        int durationMillis() {
            return frames.stream().mapToInt(Frame::millis).sum();
        }

        String frameAt(double elapsedSeconds) {
            if (!Double.isFinite(elapsedSeconds) || elapsedSeconds < 0 || elapsedSeconds > 120.001) {
                throw new IllegalArgumentException("Invalid scene effect elapsed time");
            }
            long elapsed = (long) Math.floor(elapsedSeconds * 1000 + 1e-7);
            int duration = durationMillis();
            if (!loop && elapsed >= duration) {
                return null;
            }
            elapsed %= duration;
            for (var frame : frames) {
                if (elapsed < frame.millis()) {
                    return frame.image();
                }
                elapsed -= frame.millis();
            }
            throw new IllegalStateException("Invalid effect timeline");
        }
    }

    record Placement(String id, String image, TilePosition tile, int offsetX, int offsetY,
                     Layer layer, String flag, boolean expected) {
        Placement {
            checkOffset(offsetX, offsetY);
            if (layer == Layer.SCREEN) {
                throw new IllegalArgumentException("Map prop must use a map layer");
            }
        }

        boolean visible(Map<String, Boolean> flags) {
            return flag == null || flags.getOrDefault(flag, false) == expected;
        }
    }

    private final Map<String, String> storyIcons;
    private final Map<String, Clip> effects;
    private final Map<String, List<Placement>> props;

    private SceneArtPlan(Map<String, String> storyIcons, Map<String, Clip> effects,
                         Map<String, List<Placement>> props) {
        this.storyIcons = Map.copyOf(storyIcons);
        this.effects = Map.copyOf(effects);
        var copy = new HashMap<String, List<Placement>>();
        props.forEach((map, entries) -> copy.put(map, entries.stream()
            .sorted(java.util.Comparator.comparing(Placement::id)).toList()));
        this.props = Map.copyOf(copy);
    }

    static SceneArtPlan parse(Properties p, EventCatalog catalog, StoryJournal journal,
                              Map<String, StaticImageAssets.Definition> images) {
        var knownItems = new HashSet<String>();
        journal.items().forEach(item -> knownItems.add(item.id()));
        var flags = new HashSet<String>();
        catalog.maps().values().forEach(map -> map.events().forEach(event -> event.actions()
            .forEach(action -> flags.addAll(EventDefinition.writtenFlags(action)))));
        var storyIcons = new HashMap<String, String>();
        var effects = new HashMap<String, Clip>();
        var props = new HashMap<String, List<Placement>>();
        for (String key : p.stringPropertyNames()) {
            if (key.startsWith("storyItemIcon.")) {
                String id = key.substring("storyItemIcon.".length());
                if (!knownItems.contains(id)) {
                    throw new IllegalArgumentException("Unknown story item: " + id);
                }
                storyIcons.put(id, image(images, required(p, key)));
            } else if (key.startsWith("sceneEffect.") && key.endsWith(".frames")) {
                String id = checkedId(key.substring("sceneEffect.".length(), key.length() - ".frames".length()));
                String prefix = "sceneEffect." + id + ".";
                var frames = new ArrayList<Frame>();
                for (String row : required(p, key).split(";", -1)) {
                    String[] fields = row.split(":", -1);
                    if (fields.length != 2 || frames.size() >= 64) {
                        throw new IllegalArgumentException("Invalid scene effect frames: " + id);
                    }
                    frames.add(new Frame(image(images, fields[0]), Integer.parseInt(fields[1])));
                }
                int[] offset = pair(required(p, prefix + "offset"));
                effects.put(id, new Clip(frames, bool(required(p, prefix + "loop")),
                    Layer.valueOf(required(p, prefix + "layer")), offset[0], offset[1]));
            } else if (key.startsWith("mapProp.") && key.endsWith(".image")) {
                String[] parts = key.split("\\.", -1);
                if (parts.length != 4) {
                    throw new IllegalArgumentException("Invalid map prop key: " + key);
                }
                String mapId = checkedId(parts[1]);
                String id = checkedId(parts[2]);
                String prefix = "mapProp." + mapId + "." + id + ".";
                int[] tile = pair(required(p, prefix + "tile"));
                if (!catalog.map(mapId).collision().grid().contains(tile[0], tile[1])) {
                    throw new IllegalArgumentException("Map prop outside map: " + key);
                }
                int[] offset = pair(required(p, prefix + "offset"));
                String flag = (String) p.remove(prefix + "flag");
                Object rawExpected = p.remove(prefix + "expected");
                if (flag == null && rawExpected != null
                    || flag != null && (!flags.contains(flag) || rawExpected == null)) {
                    throw new IllegalArgumentException("Invalid map prop flag: " + key);
                }
                props.computeIfAbsent(mapId, ignored -> new ArrayList<>()).add(new Placement(
                    id, image(images, required(p, key)), new TilePosition(tile[0], tile[1]),
                    offset[0], offset[1], Layer.valueOf(required(p, prefix + "layer")),
                    flag, rawExpected != null && bool(rawExpected.toString())));
            }
        }
        return new SceneArtPlan(storyIcons, effects, props);
    }

    private static String checkedId(String id) {
        if (!id.matches("[A-Za-z0-9_-]{1,80}")) {
            throw new IllegalArgumentException("Invalid scene art ID: " + id);
        }
        return id;
    }

    private static String required(Properties p, String key) {
        Object value = p.remove(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing scene art key: " + key);
        }
        return value.toString();
    }

    private static String image(Map<String, StaticImageAssets.Definition> images, String id) {
        if (!images.containsKey(id)) {
            throw new IllegalArgumentException("Unknown scene image: " + id);
        }
        return id;
    }

    private static boolean bool(String value) {
        if (!value.equals("true") && !value.equals("false")) {
            throw new IllegalArgumentException("Invalid scene boolean");
        }
        return Boolean.parseBoolean(value);
    }

    private static int[] pair(String value) {
        String[] parts = value.split(",", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Expected scene coordinate pair");
        }
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }

    private static void checkOffset(int x, int y) {
        if (Math.abs((long) x) > 4096 || Math.abs((long) y) > 4096) {
            throw new IllegalArgumentException("Scene art offset out of bounds");
        }
    }

    String storyIcon(String itemId) {
        return itemId == null ? null : storyIcons.get(itemId);
    }

    Clip effect(String id) {
        var found = effects.get(id);
        if (found == null) {
            throw new IllegalArgumentException("Unknown scene effect: " + id);
        }
        return found;
    }

    List<Placement> placements(String mapId) {
        return props.getOrDefault(mapId, List.of());
    }
}
