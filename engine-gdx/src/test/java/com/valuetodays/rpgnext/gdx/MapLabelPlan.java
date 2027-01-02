package com.valuetodays.rpgnext.gdx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Offline label experiment. All rectangles use viewport units, origin at lower left. */
final class MapLabelPlan {
    record Label(String id, int priority, float center, float top, float width, float height) {
        Box box(int lane, float viewport, float viewHeight) {
            float left = Math.clamp(center - width / 2, 0f, Math.max(0f, viewport - width));
            float baseline = Math.clamp(top - height, 0f, Math.max(0f, viewHeight - height));
            return new Box(left, baseline + lane * (height + 3), width, height);
        }
    }

    record Box(float x, float y, float w, float h) {
        boolean overlaps(Box b) {
            return x < b.x + b.w + 2 && b.x < x + w + 2 && y < b.y + b.h + 2 && b.y < y + h + 2;
        }
        boolean fits(float width, float height) {
            return x >= 0 && y >= 0 && x + w <= width && y + h <= height;
        }
    }

    record Result(Map<String, Box> placed, List<String> unresolved, int collisions, int clipped) {}
    private final Map<String, Integer> lanes = new HashMap<>();

    Result layout(List<Label> labels, float width, float height) {
        var placed = new HashMap<String, Box>();
        var next = new HashMap<String, Integer>();
        var unresolved = new ArrayList<String>();
        var original = new ArrayList<Box>();
        int collisions = 0;
        int clipped = 0;
        for (var label : labels.stream().sorted(Comparator.comparingInt(Label::priority)
                .thenComparing(Label::id)).toList()) {
            var raw = new Box(label.center - label.width / 2, label.top - label.height, label.width, label.height);
            if (!raw.fits(width, height)) {
                clipped++;
            }
            for (var previous : original) {
                if (raw.overlaps(previous)) {
                    collisions++;
                }
            }
            original.add(raw);
            if (label.width <= 0 || label.height <= 0 || next.containsKey(label.id) || unresolved.contains(label.id)) {
                throw new IllegalArgumentException(label.id);
            }
            for (int lane : new int[]{lanes.getOrDefault(label.id, 0), 0, 1, 2, 3, -1, -2, -3, 4, -4, 5, -5, 6, -6}) {
                Box box = label.box(lane, width, height);
                if (box.fits(width, height) && placed.values().stream().noneMatch(box::overlaps)) {
                    placed.put(label.id, box);
                    next.put(label.id, lane);
                    break;
                }
            }
            if (!placed.containsKey(label.id)) {
                unresolved.add(label.id);
            }
        }
        lanes.clear();
        lanes.putAll(next);
        return new Result(Map.copyOf(placed), List.copyOf(unresolved), collisions, clipped);
    }
}
