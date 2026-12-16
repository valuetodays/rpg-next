package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.TileMap;
import java.util.Objects;

/** Fixed-size world camera that follows the player and clamps to the active map. */
final class ExplorationCamera {
    static final float VIEW_WIDTH = 690f;
    static final float VIEW_HEIGHT = 337f;
    static final float VIEW_LEFT = 135f;
    static final float VIEW_BOTTOM = 139f;
    private static final float FOLLOW_RATE = 12f;

    private final OrthographicCamera camera = new OrthographicCamera(VIEW_WIDTH, VIEW_HEIGHT);
    private String mapId;
    private long mapLoadId = Long.MIN_VALUE;

    ExplorationCamera() {
        camera.position.set(VIEW_WIDTH / 2f, VIEW_HEIGHT / 2f, 0f);
        camera.update();
    }

    void update(TileMap grid, GroundAnchor player, String nextMapId, long nextMapLoadId, float elapsed) {
        Objects.requireNonNull(grid);
        Objects.requireNonNull(player);
        if (nextMapId == null || nextMapId.isBlank()) {
            throw new IllegalArgumentException("Missing active map ID");
        }
        if (!Float.isFinite(elapsed) || elapsed < 0f) {
            throw new IllegalArgumentException("Invalid camera elapsed time");
        }

        float targetX = clampCenter(player.x(), grid.worldWidth(), camera.viewportWidth);
        float targetY = clampCenter(player.y() + grid.tileSize(), grid.worldHeight(), camera.viewportHeight);
        boolean mapChanged = !nextMapId.equals(mapId) || nextMapLoadId != mapLoadId;
        if (mapChanged) {
            camera.position.set(targetX, targetY, 0f);
            mapId = nextMapId;
            mapLoadId = nextMapLoadId;
        } else {
            float alpha = 1f - (float) Math.exp(-FOLLOW_RATE * elapsed);
            camera.position.x += (targetX - camera.position.x) * alpha;
            camera.position.y += (targetY - camera.position.y) * alpha;
            camera.position.x = clampCenter(camera.position.x, grid.worldWidth(), camera.viewportWidth);
            camera.position.y = clampCenter(camera.position.y, grid.worldHeight(), camera.viewportHeight);
        }
        camera.update();
    }

    private static float clampCenter(float target, float worldSize, float viewSize) {
        if (worldSize <= viewSize) {
            return worldSize / 2f;
        }
        float halfView = viewSize / 2f;
        return Math.max(halfView, Math.min(worldSize - halfView, target));
    }

    int firstTileX(TileMap grid) {
        return firstVisibleTile(camera.position.x, camera.viewportWidth, grid.columns(), grid.tileSize());
    }

    int endTileX(TileMap grid) {
        return endVisibleTile(camera.position.x, camera.viewportWidth, grid.columns(), grid.tileSize());
    }

    int firstTileY(TileMap grid) {
        return firstVisibleTile(camera.position.y, camera.viewportHeight, grid.rows(), grid.tileSize());
    }

    int endTileY(TileMap grid) {
        return endVisibleTile(camera.position.y, camera.viewportHeight, grid.rows(), grid.tileSize());
    }

    private static int firstVisibleTile(float center, float viewSize, int tileCount, int tileSize) {
        float edge = center - viewSize / 2f;
        return Math.max(0, Math.min(tileCount, (int) Math.floor(edge / tileSize)));
    }

    private static int endVisibleTile(float center, float viewSize, int tileCount, int tileSize) {
        float edge = center + viewSize / 2f;
        return Math.max(0, Math.min(tileCount, (int) Math.ceil(edge / tileSize)));
    }

    OrthographicCamera camera() {
        return camera;
    }
}
