package com.valuetodays.rpgnext.core;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable collection of spatial maps. Validates Tiled-authored destination
 * references without introducing story actions or presentation dependencies.
 */
public record MapSpatialCatalog(Map<String, MapSpatialData> maps) {
    public MapSpatialCatalog {
        Objects.requireNonNull(maps);
        maps = Map.copyOf(maps);
        if (maps.isEmpty()) {
            throw new IllegalArgumentException("No spatial maps");
        }

        for (var entry : maps.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Spatial map key mismatch: " + entry.getKey());
            }
        }
        for (var map : maps.values()) {
            for (var trigger : map.triggers()) {
                String targetMapId = trigger.targetMapId();
                if (targetMapId != null && !maps.containsKey(targetMapId)) {
                    throw new IllegalArgumentException("Unknown spatial map destination: "
                        + map.id() + "/" + trigger.objectName() + " -> " + targetMapId);
                }
            }
        }
    }

    public MapSpatialData map(String id) {
        MapSpatialData map = maps.get(id);
        if (map == null) {
            throw new IllegalArgumentException("Unknown spatial map: " + id);
        }
        return map;
    }
}
