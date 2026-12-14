package com.valuetodays.rpgnext.core;

import java.util.Set;

/** Immutable static collision cells. */
public record CollisionMap(TileMap grid, Set<TilePosition> blocked) {
    public CollisionMap {
        java.util.Objects.requireNonNull(grid);
        blocked = Set.copyOf(blocked);
        for (var tile : blocked) {
            if (!grid.contains(tile.x(), tile.y())) {
                throw new IllegalArgumentException("Blocked tile outside map: " + tile);
            }
        }
    }

    public boolean isWalkable(TilePosition tile) {
        return grid.contains(tile.x(), tile.y()) && !blocked.contains(tile);
    }
}
