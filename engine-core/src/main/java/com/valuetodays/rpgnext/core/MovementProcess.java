package com.valuetodays.rpgnext.core;

/** Immutable snapshot of a step; duration is captured at acceptance. */
public record MovementProcess(TilePosition from, TilePosition target,
                              GridMovement.Direction direction,
                              double elapsedSeconds, double durationSeconds) {
    public double progress() {
        return elapsedSeconds / durationSeconds;
    }

    GroundAnchor anchor(TileMap grid) {
        var a = GroundAnchor.atTile(grid, from.x(), from.y());
        var b = GroundAnchor.atTile(grid, target.x(), target.y());
        double t = progress();
        return new GroundAnchor((float) (a.x() + (b.x() - a.x()) * t),
                                (float) (a.y() + (b.y() - a.y()) * t));
    }
}
