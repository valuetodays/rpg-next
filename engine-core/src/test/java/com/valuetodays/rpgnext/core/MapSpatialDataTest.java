package com.valuetodays.rpgnext.core;

import com.valuetodays.rpgnext.core.MapSpatialData.TriggerMode;
import com.valuetodays.rpgnext.core.event.GridRegion;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MapSpatialDataTest {
    @Test
    void exposesValidatedNamedSpatialDataAsImmutableCollections() {
        var map = spatialMap("M01", "M02");

        assertEquals(new TileMap(4, 4, 32), map.grid());
        assertEquals(new TilePosition(1, 1), map.defaultSpawn());
        assertEquals(new TilePosition(1, 2), map.spawnPoint("return"));
        assertEquals(new TilePosition(2, 2), map.actorAnchor("innkeeper"));
        assertEquals(TriggerMode.INTERACT, map.triggers().getFirst().mode());
        assertEquals("M02", map.triggers().getFirst().targetMapId());
        assertThrows(UnsupportedOperationException.class,
            () -> map.spawnPoints().put("extra", new TilePosition(3, 3)));
        assertThrows(IllegalArgumentException.class, () -> map.spawnPoint("missing"));
    }

    @Test
    void rejectsBlockedSpawnPointsAndActorAnchors() {
        var grid = new TileMap(4, 4, 32);
        var collision = new CollisionMap(grid, Set.of(new TilePosition(0, 0)));

        assertThrows(IllegalArgumentException.class, () -> new MapSpatialData(
            "M01",
            collision,
            Map.of("player", new TilePosition(0, 0)),
            Map.of(),
            Map.of(),
            List.of()));

        assertThrows(IllegalArgumentException.class, () -> new MapSpatialData(
            "M01",
            collision,
            Map.of("player", new TilePosition(1, 1)),
            Map.of("innkeeper", new TilePosition(0, 0)),
            Map.of(),
            List.of()));
    }

    @Test
    void rejectsTriggersWithoutRegionsAndConflictingRegionMetadata() {
        var grid = new TileMap(4, 4, 32);
        var collision = new CollisionMap(grid, Set.of());
        var region = GridRegion.tile("door", new TilePosition(1, 2));

        assertThrows(IllegalArgumentException.class, () -> new MapSpatialData(
            "M01",
            collision,
            Map.of("player", new TilePosition(1, 1)),
            Map.of(),
            Map.of(),
            List.of(new MapSpatialData.TriggerRegion("door-exit", "missing",
                TriggerMode.INTERACT, "M02"))));

        assertThrows(IllegalArgumentException.class, () -> new MapSpatialData(
            "M01",
            collision,
            Map.of("player", new TilePosition(1, 1)),
            Map.of(),
            Map.of("door", region),
            List.of(
                new MapSpatialData.TriggerRegion("door-a", "door", TriggerMode.INTERACT, "M02"),
                new MapSpatialData.TriggerRegion("door-b", "door", TriggerMode.POSITION, "M02"))));
    }

    @Test
    void spatialCatalogValidatesCrossMapDestinations() {
        var source = spatialMap("M01", "M02");
        var destination = spatialMap("M02", null);

        assertThrows(IllegalArgumentException.class,
            () -> new MapSpatialCatalog(Map.of("M01", source)));
        var catalog = new MapSpatialCatalog(Map.of("M01", source, "M02", destination));
        assertEquals("M02", catalog.map("M02").id());
    }

    private static MapSpatialData spatialMap(String id, String targetMapId) {
        var grid = new TileMap(4, 4, 32);
        var collision = new CollisionMap(grid, Set.of());
        return new MapSpatialData(
            id,
            collision,
            Map.of(
                "player", new TilePosition(1, 1),
                "return", new TilePosition(1, 2)),
            Map.of("innkeeper", new TilePosition(2, 2)),
            Map.of("door", GridRegion.tile("door", new TilePosition(1, 3))),
            List.of(new MapSpatialData.TriggerRegion("door-exit", "door",
                TriggerMode.INTERACT, targetMapId)));
    }
}
