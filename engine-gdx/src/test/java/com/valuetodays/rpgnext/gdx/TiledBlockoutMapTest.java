package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.MapSpatialCatalog;
import com.valuetodays.rpgnext.core.MapSpatialData;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TiledBlockoutMapTest {
    private static TiledBlockoutMap load(String file) throws Exception {
        try (InputStream input = TiledBlockoutMapTest.class.getResourceAsStream("/maps/chapter-01/" + file)) {
            assertNotNull(input, file);
            return TiledBlockoutMap.load(input);
        }
    }

    @Test
    void sharedTilesetAndAtlasArePackaged() throws Exception {
        try (InputStream tileset = TiledBlockoutMapTest.class.getResourceAsStream("/tilesets/chapter-01-blockout.tsj");
             InputStream image = TiledBlockoutMapTest.class.getResourceAsStream("/tilesets/chapter-01-blockout.png")) {
            assertNotNull(tileset);
            assertNotNull(image);
            var root = new com.badlogic.gdx.utils.JsonReader().parse(new java.io.InputStreamReader(tileset, java.nio.charset.StandardCharsets.UTF_8));
            assertEquals(16, root.getInt("tilecount"));
            assertEquals(32, root.getInt("tilewidth"));
            assertEquals(32, root.getInt("tileheight"));
            assertEquals("chapter-01-blockout.png", root.getString("image"));
        }
    }

    @Test
    void allEightChapterMapsLoadWithExpectedDimensionsAndLayers() throws Exception {
        var cases = new Object[][] {
            {"m01-qingxi-village.tmj", "M01", 48, 36},
            {"m02-linxi-inn.tmj", "M02", 22, 16},
            {"m03-pharmacy.tmj", "M03", 18, 14},
            {"m04-east-bank.tmj", "M04", 44, 28},
            {"m05-old-warehouse.tmj", "M05", 22, 16},
            {"m07-inn-kitchen.tmj", "M07", 12, 10},
            {"m08-elder-home.tmj", "M08", 8, 7},
            {"m09-equipment-shop.tmj", "M09", 10, 8}
        };
        for (var entry : cases) {
            var map = load((String) entry[0]);
            assertEquals(entry[1], map.id());
            assertEquals((int) entry[2], map.width());
            assertEquals((int) entry[3], map.height());
            assertEquals(32, map.tileWidth());
            assertEquals(1, map.firstGid());
            assertTrue(map.tilesetSource().endsWith("chapter-01-blockout.tsj"));
            assertEquals(Set.of("Ground", "Ground Decoration", "Entities", "Foreground"),
                map.tileLayers().stream().map(TiledBlockoutMap.TileLayer::name).collect(java.util.stream.Collectors.toSet()));
            assertEquals(Set.of("Collision", "Triggers", "SpawnPoints", "Actors"), map.objectLayers().keySet());
            assertTrue(map.collision().isWalkable(map.spawns().get("player")));
            for (var spawn : map.spawns().entrySet()) {
                assertTrue(map.collision().isWalkable(spawn.getValue()), map.id() + "/" + spawn.getKey());
            }
            if (map.id().equals("M04")) {
                assertEquals(Set.of("liuqinghe", "kite_thug"), map.actors().keySet());
            } else {
                assertFalse(map.actors().isEmpty());
            }
            for (var actor : map.actors().entrySet()) {
                assertTrue(map.collision().isWalkable(actor.getValue()), map.id() + "/" + actor.getKey());
            }
            for (var layer : map.tileLayers()) {
                for (int gid : layer.data()) {
                    assertTrue(gid >= 0 && gid <= 16, map.id() + "/" + layer.name() + " GID " + gid);
                }
            }
            for (var region : map.regions().values()) {
                assertFalse(region.tiles().isEmpty());
                for (var tile : region.tiles()) {
                    assertTrue(map.collision().grid().contains(tile.x(), tile.y()));
                }
            }
        }
    }

    @Test
    void villageCreekIsBlockedExceptAtBridgeAndBuildingDoorsAreOnTheirWalls() throws Exception {
        var map = load("m01-qingxi-village.tmj");
        assertFalse(map.collision().isWalkable(new TilePosition(26, 10)));
        assertTrue(map.collision().isWalkable(new TilePosition(26, 17)));
        assertFalse(map.collision().isWalkable(new TilePosition(18, 21)));
        assertTrue(map.collision().isWalkable(new TilePosition(18, 20)));
        assertFalse(map.collision().isWalkable(new TilePosition(33, 21)));
        assertTrue(map.collision().isWalkable(new TilePosition(33, 20)));
        assertReachable(map, new TilePosition(9, 17), new TilePosition(18, 20));
        assertReachable(map, new TilePosition(9, 17), new TilePosition(33, 20));
        assertReachable(map, new TilePosition(9, 17), new TilePosition(44, 17));
    }

    @Test
    void eastBankDockAndWarehouseDoorAreConnected() throws Exception {
        var map = load("m04-east-bank.tmj");
        assertFalse(map.collision().isWalkable(new TilePosition(4, 3)));
        assertTrue(map.collision().isWalkable(new TilePosition(11, 6)));
        assertFalse(map.collision().isWalkable(new TilePosition(21, 8)));
        assertTrue(map.collision().isWalkable(new TilePosition(21, 9)));
        assertFalse(map.collision().isWalkable(new TilePosition(26, 17)));
        assertTrue(map.collision().isWalkable(new TilePosition(26, 16)));
        assertReachable(map, new TilePosition(3, 14), new TilePosition(11, 10));
        assertReachable(map, new TilePosition(3, 14), new TilePosition(21, 9));
        assertReachable(map, new TilePosition(3, 14), new TilePosition(26, 16));
    }

    @Test
    void innHasWalkableRoutesToRestCounterAndInquiryPositions() throws Exception {
        var map = load("m02-linxi-inn.tmj");
        assertFalse(map.collision().isWalkable(new TilePosition(10, 0)));
        assertTrue(map.collision().isWalkable(new TilePosition(10, 2)));
        assertTrue(map.collision().isWalkable(new TilePosition(3, 12)));
        assertFalse(map.collision().isWalkable(new TilePosition(3, 13)));
        assertFalse(map.collision().isWalkable(new TilePosition(17, 11)));
        assertTrue(map.collision().isWalkable(new TilePosition(17, 10)));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(3, 12));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(17, 10));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(10, 8));
    }

    @Test
    void pharmacyHasWalkableRoutesToPatientAndShopCounter() throws Exception {
        var map = load("m03-pharmacy.tmj");
        assertFalse(map.collision().isWalkable(new TilePosition(2, 7)));
        assertFalse(map.collision().isWalkable(new TilePosition(13, 8)));
        assertTrue(map.collision().isWalkable(new TilePosition(13, 7)));
        assertReachable(map, new TilePosition(8, 2), new TilePosition(8, 8));
        assertReachable(map, new TilePosition(8, 2), new TilePosition(13, 7));
    }

    @Test
    void warehouseKeepsTheFullTenByEightConfrontationAreaOpen() throws Exception {
        var map = load("m05-old-warehouse.tmj");
        for (int y = 4; y <= 11; y++) {
            for (int x = 7; x <= 16; x++) {
                assertTrue(map.collision().isWalkable(new TilePosition(x, y)), x + "," + y);
            }
        }
        assertFalse(map.collision().isWalkable(new TilePosition(4, 9)));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(9, 7));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(12, 7));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(8, 10));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(15, 5));
        assertReachable(map, new TilePosition(10, 2), new TilePosition(8, 9));
    }


    @Test
    void chapterOneCatalogLoadsAllMapsAndValidatesNamedReturnSpawns() throws Exception {
        var maps = ChapterOneTiledMaps.load(TiledBlockoutMapTest.class.getClassLoader());
        MapSpatialCatalog catalog = maps.spatialCatalog();

        assertEquals(Set.of("M01", "M02", "M03", "M04", "M05", "M07", "M08", "M09"), catalog.maps().keySet());
        assertEquals(new TilePosition(9, 17), catalog.map("M01").defaultSpawn());
        assertEquals(new TilePosition(33, 19), catalog.map("M01").spawnPoint("from_inn"));
        assertEquals(new TilePosition(18, 19), catalog.map("M01").spawnPoint("from_pharmacy"));
        assertEquals(new TilePosition(43, 17), catalog.map("M01").spawnPoint("from_m04"));
        assertEquals(new TilePosition(26, 15), catalog.map("M04").spawnPoint("from_warehouse"));
        assertTrue(catalog.map("M05").actorAnchors().containsKey("shen"));
        assertFalse(catalog.map("M05").spawnPoints().containsKey("shen"));
    }

    @Test
    void mapTransferPointsUseDeclaredPositionOrWallInteractionTriggers() throws Exception {
        var catalog = ChapterOneTiledMaps.load(TiledBlockoutMapTest.class.getClassLoader()).spatialCatalog();

        assertTrigger(catalog.map("M01"), "east-exit", MapSpatialData.TriggerMode.POSITION, "M04");
        assertTrigger(catalog.map("M01"), "inn-door", MapSpatialData.TriggerMode.POSITION, "M02");
        assertTrigger(catalog.map("M01"), "pharmacy-door", MapSpatialData.TriggerMode.POSITION, "M03");
        assertTrigger(catalog.map("M02"), "inn-exit", MapSpatialData.TriggerMode.POSITION, "M01");
        assertTrigger(catalog.map("M03"), "pharmacy-exit", MapSpatialData.TriggerMode.POSITION, "M01");
        assertTrigger(catalog.map("M04"), "west-village-exit", MapSpatialData.TriggerMode.POSITION, "M01");
        assertTrigger(catalog.map("M04"), "warehouse-door", MapSpatialData.TriggerMode.POSITION, "M05");
        assertTrigger(catalog.map("M05"), "warehouse-exit", MapSpatialData.TriggerMode.POSITION, "M04");
        assertTrigger(catalog.map("M01"), "elder-home-door", MapSpatialData.TriggerMode.POSITION, "M08");
        assertTrigger(catalog.map("M08"), "elder-home-exit", MapSpatialData.TriggerMode.POSITION, "M01");
        assertTrigger(catalog.map("M01"), "equipment-shop-door", MapSpatialData.TriggerMode.POSITION, "M09");
        assertTrigger(catalog.map("M09"), "equipment-shop-exit", MapSpatialData.TriggerMode.POSITION, "M01");
        assertTrigger(catalog.map("M01"), "chapter-exit", MapSpatialData.TriggerMode.POSITION, null);
        for (var map : catalog.maps().values()) {
            var marked = new HashSet<TilePosition>();
            for (var trigger : map.triggers()) {
                if (trigger.targetMapId() == null && !trigger.regionId().equals("chapter_exit")) {
                    continue;
                }
                var tiles = map.regions().get(trigger.regionId()).tiles();
                assertEquals(1, tiles.size());
                var tile = tiles.iterator().next();
                assertEquals(MapSpatialData.TriggerMode.POSITION, trigger.mode());
                assertTrue(map.collision().isWalkable(tile));
                if (map.id().equals("M08") && trigger.regionId().equals("exit_elder_home")) {
                    assertEquals(new TilePosition(1, 2), tile);
                    assertFalse(map.collision().isWalkable(new TilePosition(0, 2)));
                }
                assertFalse(map.spawnPoints().containsValue(tile));
                assertFalse(map.actorAnchors().containsValue(tile));
                assertTrue(marked.add(tile));
            }
        }
    }

    private static void assertTrigger(MapSpatialData map, String objectName,
                                      MapSpatialData.TriggerMode mode, String targetMapId) {
        var trigger = map.triggers().stream()
            .filter(candidate -> candidate.objectName().equals(objectName))
            .findFirst()
            .orElseThrow();
        assertEquals(mode, trigger.mode(), map.id() + "/" + objectName);
        assertEquals(targetMapId, trigger.targetMapId(), map.id() + "/" + objectName);
        assertTrue(map.regions().containsKey(trigger.regionId()), map.id() + "/" + objectName);
    }

    private static void assertReachable(TiledBlockoutMap map, TilePosition start, TilePosition target) {
        assertTrue(reachable(map, start).contains(target), map.id() + " cannot reach " + target);
    }

    private static Set<TilePosition> reachable(TiledBlockoutMap map, TilePosition start) {
        var visited = new HashSet<TilePosition>();
        var queue = new ArrayDeque<TilePosition>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            var current = queue.removeFirst();
            for (var next : new TilePosition[] {
                new TilePosition(current.x() + 1, current.y()),
                new TilePosition(current.x() - 1, current.y()),
                new TilePosition(current.x(), current.y() + 1),
                new TilePosition(current.x(), current.y() - 1)
            }) {
                if (map.collision().isWalkable(next) && visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return visited;
    }
}
