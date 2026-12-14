package com.valuetodays.rpgnext.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Single-tile dynamic occupants. Mutated only by movement rules. */
final class EntityOccupancy {
    private final Map<String, TilePosition> positions = new HashMap<>();
    private final Map<TilePosition, String> occupants = new HashMap<>();

    EntityOccupancy(CollisionMap collision, Map<String, TilePosition> initial) {
        for (var entry : initial.entrySet()) {
            String id = entry.getKey();
            TilePosition tile = entry.getValue();
            if (id == null || id.isBlank() || tile == null || !collision.isWalkable(tile)) {
                throw new IllegalArgumentException("Invalid initial occupant: " + id);
            }
            if (occupants.putIfAbsent(tile, id) != null) {
                throw new IllegalArgumentException("Duplicate occupied tile: " + tile);
            }
            positions.put(id, tile);
        }
    }

    TilePosition position(String id) {
        return Objects.requireNonNull(positions.get(id), "Unknown occupant: " + id);
    }

    String occupantAt(TilePosition tile) {
        return occupants.get(tile);
    }

    Map<String, TilePosition> snapshot() {
        return Map.copyOf(positions);
    }

    void relocate(String id, TilePosition target) {
        TilePosition previous = position(id);
        if (occupants.containsKey(target)) {
            throw new IllegalStateException("Target occupied: " + target);
        }
        occupants.remove(previous);
        occupants.put(target, id);
        positions.put(id, target);
    }
}
