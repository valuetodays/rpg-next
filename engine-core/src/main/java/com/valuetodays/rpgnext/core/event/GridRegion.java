package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.Set;

/** Logical tile membership, independent of collision and presentation. */
public record GridRegion(String id, Set<TilePosition> tiles) {
    public GridRegion {
        EventDefinition.requireId(id);
        tiles = Set.copyOf(tiles);
        if (tiles.isEmpty()) {
            throw new IllegalArgumentException("Empty region: " + id);
        }
    }

    public static GridRegion tile(String id, TilePosition tile) {
        return new GridRegion(id, Set.of(tile));
    }

    public boolean contains(TilePosition tile) {
        return tiles.contains(tile);
    }
}
