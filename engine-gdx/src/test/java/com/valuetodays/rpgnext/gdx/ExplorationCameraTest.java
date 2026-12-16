package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.TileMap;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExplorationCameraTest {
    @Test
    void largeMapUsesAStableViewportInsteadOfScalingTheWholeMapToFit() {
        var grid = new TileMap(48, 36, 32);
        var player = GroundAnchor.atTile(grid, 24, 18);
        var camera = new ExplorationCamera();

        camera.update(grid, player, "M01", 1, 0.016f);

        assertEquals(ExplorationCamera.VIEW_WIDTH, camera.camera().viewportWidth);
        assertEquals(ExplorationCamera.VIEW_HEIGHT, camera.camera().viewportHeight);
        assertEquals(player.x(), camera.camera().position.x, 0.001f);
        assertEquals(player.y() + grid.tileSize(), camera.camera().position.y, 0.001f);
        assertTrue(camera.endTileX(grid) - camera.firstTileX(grid) < grid.columns());
        assertTrue(camera.endTileY(grid) - camera.firstTileY(grid) < grid.rows());
    }

    @Test
    void cameraClampsAtEveryEdgeOfALargeMap() {
        var grid = new TileMap(48, 36, 32);
        var camera = new ExplorationCamera();

        camera.update(grid, GroundAnchor.atTile(grid, 0, 0), "M01", 1, 0.016f);
        assertEquals(ExplorationCamera.VIEW_WIDTH / 2f, camera.camera().position.x, 0.001f);
        assertEquals(ExplorationCamera.VIEW_HEIGHT / 2f, camera.camera().position.y, 0.001f);

        camera.update(grid, GroundAnchor.atTile(grid, 47, 35), "M01", 2, 0.016f);
        assertEquals(grid.worldWidth() - ExplorationCamera.VIEW_WIDTH / 2f,
            camera.camera().position.x, 0.001f);
        assertEquals(grid.worldHeight() - ExplorationCamera.VIEW_HEIGHT / 2f,
            camera.camera().position.y, 0.001f);
    }

    @Test
    void mapTransferSnapsCameraToTheNewMapInsteadOfSweepingAcrossWorlds() {
        var first = new TileMap(48, 36, 32);
        var second = new TileMap(44, 28, 32);
        var camera = new ExplorationCamera();

        camera.update(first, GroundAnchor.atTile(first, 24, 18), "M01", 1, 0.016f);
        camera.update(second, GroundAnchor.atTile(second, 43, 27), "M04", 2, 0.016f);

        assertEquals(second.worldWidth() - ExplorationCamera.VIEW_WIDTH / 2f,
            camera.camera().position.x, 0.001f);
        assertEquals(second.worldHeight() - ExplorationCamera.VIEW_HEIGHT / 2f,
            camera.camera().position.y, 0.001f);
    }

    @Test
    void cameraCentersMapsSmallerThanItsViewportAndCullsOnlyExistingTiles() {
        var grid = new TileMap(18, 14, 32);
        var camera = new ExplorationCamera();

        camera.update(grid, GroundAnchor.atTile(grid, 3, 2), "M03", 1, 0.016f);

        assertEquals(grid.worldWidth() / 2f, camera.camera().position.x, 0.001f);
        assertEquals(0, camera.firstTileX(grid));
        assertEquals(grid.columns(), camera.endTileX(grid));
        assertEquals(0, camera.firstTileY(grid));
        assertTrue(camera.endTileY(grid) <= grid.rows());
    }

    @Test
    void cameraFollowsPlayerSmoothlyWithinTheSameMapLoad() {
        var grid = new TileMap(48, 36, 32);
        var camera = new ExplorationCamera();
        camera.update(grid, GroundAnchor.atTile(grid, 24, 18), "M01", 1, 0.016f);
        float before = camera.camera().position.x;

        camera.update(grid, GroundAnchor.atTile(grid, 25, 18), "M01", 1, 0.1f);

        assertTrue(camera.camera().position.x > before);
        assertTrue(camera.camera().position.x < before + grid.tileSize());
    }
}
