package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.TileMap;
import java.util.Objects;

/** Pure camera tracking and tile-culling math; the GL camera is owned by StoryGame. */
final class ExplorationCamera {
    static final float VIEW_WIDTH = 690f;
    static final float VIEW_HEIGHT = 337f;
    static final float VIEW_LEFT = 135f;
    static final float VIEW_BOTTOM = 139f;
    private static final float FOLLOW_RATE = 12f;

    private String mapId;
    private long mapLoadId = Long.MIN_VALUE;
    private float x = VIEW_WIDTH / 2f;
    private float y = VIEW_HEIGHT / 2f;

    void update(TileMap grid, GroundAnchor player, String nextMapId, long nextMapLoadId, float elapsed) {
        update(grid, player, nextMapId, nextMapLoadId, elapsed, null);
    }

    void update(TileMap grid, GroundAnchor player, String nextMapId, long nextMapLoadId,
                float elapsed, NeighborMapProjection neighbors) {
        Objects.requireNonNull(grid);
        Objects.requireNonNull(player);
        if (nextMapId == null || nextMapId.isBlank()) {
            throw new IllegalArgumentException("Missing active map ID");
        }
        if (!Float.isFinite(elapsed) || elapsed < 0f) {
            throw new IllegalArgumentException("Invalid camera elapsed time");
        }

        float targetX = clampCenter(player.x(), grid.worldWidth(), VIEW_WIDTH);
        float targetY = clampCenter(player.y() + grid.tileSize(), grid.worldHeight(), VIEW_HEIGHT);
        boolean mapChanged = !nextMapId.equals(mapId) || nextMapLoadId != mapLoadId;
        if (neighbors == null || !neighbors.active()) {
            if (mapChanged) {
                x = targetX;
                y = targetY;
                mapId = nextMapId;
                mapLoadId = nextMapLoadId;
            } else {
                float alpha = 1f - (float) Math.exp(-FOLLOW_RATE * elapsed);
                x += (targetX - x) * alpha;
                y += (targetY - y) * alpha;
                x = clampCenter(x, grid.worldWidth(), VIEW_WIDTH);
                y = clampCenter(y, grid.worldHeight(), VIEW_HEIGHT);
            }
            return;
        }

        float alpha = mapChanged ? 1f : 1f - (float) Math.exp(-FOLLOW_RATE * elapsed);
        y = mapChanged ? targetY : clampCenter(y + (targetY - y) * alpha, grid.worldHeight(), VIEW_HEIGHT);
        // The render anchor already moves continuously between tiles. Follow it one-to-one
        // instead of pulling ahead toward the seam or trailing a fast horizontal step.
        x = neighbors.limits(grid, VIEW_WIDTH).clamp(player.x());
        mapId = nextMapId;
        mapLoadId = nextMapLoadId;
    }

    private static float clampCenter(float target, float worldSize, float viewSize) {
        if (worldSize <= viewSize) {
            return worldSize / 2f;
        }
        float halfView = viewSize / 2f;
        return Math.max(halfView, Math.min(worldSize - halfView, target));
    }

    int firstTileX(TileMap grid) {
        return firstVisibleTile(x, VIEW_WIDTH, grid.columns(), grid.tileSize());
    }

    int endTileX(TileMap grid) {
        return endVisibleTile(x, VIEW_WIDTH, grid.columns(), grid.tileSize());
    }

    int firstTileY(TileMap grid) {
        return firstVisibleTile(y, VIEW_HEIGHT, grid.rows(), grid.tileSize());
    }

    int endTileY(TileMap grid) {
        return endVisibleTile(y, VIEW_HEIGHT, grid.rows(), grid.tileSize());
    }

    static int firstVisibleTile(float center, float viewSize, int tileCount, int tileSize) {
        float edge = center - viewSize / 2f;
        return Math.max(0, Math.min(tileCount, (int) Math.floor(edge / tileSize)));
    }

    static int endVisibleTile(float center, float viewSize, int tileCount, int tileSize) {
        float edge = center + viewSize / 2f;
        return Math.max(0, Math.min(tileCount, (int) Math.ceil(edge / tileSize)));
    }

    float x() {
        return x;
    }

    float y() {
        return y;
    }
}
