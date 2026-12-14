package com.valuetodays.rpgnext.core;

/** A world-space ground position, independent of visual size and camera. */
public record GroundAnchor(float x, float y) {
    public GroundAnchor {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Ground anchor must be finite");
        }
        // Canonicalize signed zero so coincident ground positions tie in sorting.
        if (x == 0f) {
            x = 0f;
        }
        if (y == 0f) {
            y = 0f;
        }
    }

    public static GroundAnchor atTile(TileMap map, int x, int y) {
        if (!map.contains(x,y)) {
            throw new IllegalArgumentException("Tile outside map");
        }
        return new GroundAnchor(WorldGeometry.center(x,map.tileSize()),WorldGeometry.center(y,map.tileSize()));
    }
}
