package com.valuetodays.rpgnext.core;

/** Immutable grid geometry; no presentation or runtime player state. */
public record TileMap(int columns, int rows, int tileSize) {
    public TileMap {
        if (columns <= 0 || rows <= 0 || tileSize <= 0) {
            throw new IllegalArgumentException("Grid dimensions and tile size must be positive");
        }
        Math.multiplyExact(columns, tileSize);
        Math.multiplyExact(rows, tileSize);
    }

    public int worldWidth() { return columns * tileSize; }
    public int worldHeight() { return rows * tileSize; }

    public boolean contains(int x, int y) {
        return x >= 0 && y >= 0 && x < columns && y < rows;
    }
}
