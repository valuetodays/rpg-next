package com.valuetodays.rpgnext.core;

import java.util.Map;
import java.util.Objects;

/** Shared player/NPC rules: one cardinal step, no interpolation. */
public final class GridMovement {
    public enum Direction {
        LEFT(-1, 0), RIGHT(1, 0), UP(0, 1), DOWN(0, -1);

        private final int dx;
        private final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }
    }

    public record Attempt(String entityId, Direction direction, TilePosition from,
                          TilePosition target, MovementResult result, String blockingEntity) {}

    private final CollisionMap collision;
    private final EntityOccupancy occupancy;

    public GridMovement(CollisionMap collision, Map<String, TilePosition> initial) {
        this.collision = Objects.requireNonNull(collision);
        occupancy = new EntityOccupancy(collision, initial);
    }

    public TilePosition position(String id) {
        return occupancy.position(id);
    }

    public String occupantAt(TilePosition tile) {
        return occupancy.occupantAt(tile);
    }

    public Map<String, TilePosition> positions() {
        return occupancy.snapshot();
    }

    public Attempt move(String id, Direction direction) {
        Objects.requireNonNull(direction);
        var from = position(id);
        var target = new TilePosition(from.x() + direction.dx, from.y() + direction.dy);
        MovementResult result;
        String blocker = occupancy.occupantAt(target);
        if (!collision.grid().contains(target.x(), target.y())) {
            result = MovementResult.OUT_OF_BOUNDS;
        } else if (!collision.isWalkable(target)) {
            result = MovementResult.STATIC_BLOCKED;
        } else if (blocker != null) {
            result = MovementResult.ENTITY_BLOCKED;
        } else {
            occupancy.relocate(id, target);
            result = MovementResult.SUCCESS;
        }
        return new Attempt(id, direction, from, target, result, blocker);
    }
}
