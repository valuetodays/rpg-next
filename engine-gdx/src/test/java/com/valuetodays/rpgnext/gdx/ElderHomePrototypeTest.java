package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.MapSpatialCatalog;
import com.valuetodays.rpgnext.core.MapSpatialData;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.GridRegion;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ElderHomePrototypeTest {
    private static final TilePosition WAITING = tile(10, 7);
    private static final TilePosition OUTDOOR_DOOR = tile(10, 9);
    private static final TilePosition OUTDOOR_SPAWN = tile(9, 9);
    private static final TilePosition INDOOR_DOOR = tile(0, 2);
    private static final TilePosition INDOOR_CROSS = tile(1, 2);
    private static final TilePosition INDOOR_ELDER = tile(4, 3);
    private static final TilePosition INDOOR_SPAWN = tile(1, 3);
    private static final List<TilePosition> OFFSETS =
        List.of(tile(1, 0), tile(-1, 0), tile(0, 1), tile(0, -1));

    private static TilePosition tile(int x, int y) {
        return new TilePosition(x, y);
    }

    private static TiledBlockoutMap load(String path) throws Exception {
        try (var input = ElderHomePrototypeTest.class.getResourceAsStream(path)) {
            assertNotNull(input, path);
            return TiledBlockoutMap.load(input);
        }
    }

    private static TiledBlockoutMap village() throws Exception {
        return load("/fixtures/f08-01/village.tmj");
    }

    private static TiledBlockoutMap home() throws Exception {
        return load("/fixtures/f08-01/elder-home.tmj");
    }

    private static TiledBlockoutMap original() throws Exception {
        return load("/fixtures/f08-01/village-original-v8.tmj");
    }

    @Test
    void fixtureMapsMatchProductionSpatialCatalogWithDeclaredCompanionAnchor() throws Exception {
        // F08 spatial comparison is against the frozen pre-shop-relocation pack.
        var bundle = HistoricalV19.load();
        assertTrue(bundle.manifest().maps().containsKey("M08"));
        assertEquals(WAITING, bundle.maps().map("M01").actors().get("elder"));
        assertTrue(bundle.maps().map("M01").regions().containsKey("elder_home_door"));
        var village = village();
        var home = home();
        assertEquals("M01", village.id());
        assertEquals("M08", home.id());
        assertEquals(48, village.width());
        assertEquals(36, village.height());
        assertEquals(8, home.width());
        assertEquals(7, home.height());
        for (var map : List.of(village, home)) {
            assertEquals(32, map.tileWidth());
            assertEquals(1, map.firstGid());
            assertEquals("../../tilesets/chapter-01-blockout.tsj", map.tilesetSource());
            assertEquals(List.of("Ground", "Ground Decoration", "Entities", "Foreground"),
                map.tileLayers().stream().map(TiledBlockoutMap.TileLayer::name).toList());
            assertEquals(Set.of("Collision", "Triggers", "SpawnPoints", "Actors"), map.objectLayers().keySet());
            for (var layer : map.tileLayers()) {
                for (int gid : layer.data()) {
                    assertTrue(gid >= 0 && gid <= 16, map.id() + "/" + layer.name());
                }
            }
        }
        try (var input = ElderHomePrototypeTest.class.getResourceAsStream("/tilesets/chapter-01-blockout.tsj")) {
            assertNotNull(input);
            var tsj = new com.badlogic.gdx.utils.JsonReader().parse(
                new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8));
            assertEquals(16, tsj.getInt("tilecount"));
        }
        var allMaps = new HashMap<String, MapSpatialData>();
        for (String file : List.of("m02-linxi-inn.tmj", "m03-pharmacy.tmj", "m04-east-bank.tmj",
            "m05-old-warehouse.tmj", "m07-inn-kitchen.tmj")) {
            var map = load("/maps/chapter-01/" + file);
            allMaps.put(map.id(), map.spatialData());
        }
        allMaps.put(village.id(), village.spatialData());
        allMaps.put(home.id(), home.spatialData());
        var catalog = new MapSpatialCatalog(allMaps);
        assertEquals(7, catalog.maps().size());
        var formalVillage = bundle.maps().map("M01");
        var formalHome = bundle.maps().map("M08");
        // Preserve the immutable F08 layout; account for only the explicitly promoted unrelated changes:
        // F10.03B1 east-bank return spawn and F10.05A2 single-cell equipment counter.
        var priorVillage = village.spatialData();
        var updatedSpawns = new HashMap<>(priorVillage.spawnPoints());
        assertEquals(tile(42, 17), updatedSpawns.put("from_m04", tile(43, 17)));
        var updatedRegions = new HashMap<>(priorVillage.regions());
        assertEquals(new GridRegion("equipment_shop", Set.of(tile(30, 12), tile(31, 12), tile(32, 12))),
            updatedRegions.put("equipment_shop", GridRegion.tile("equipment_shop", tile(31, 12))));
        assertEquals(new MapSpatialData(priorVillage.id(), priorVillage.collision(), updatedSpawns,
            priorVillage.actorAnchors(), updatedRegions, priorVillage.triggers()), formalVillage.spatialData());
        assertEquals(home.collision(), formalHome.collision());
        var updatedHomeSpawns = new HashMap<>(home.spawns());
        assertEquals(INDOOR_SPAWN, updatedHomeSpawns.put("player", tile(2, 2)));
        assertEquals(updatedHomeSpawns, formalHome.spawns());
        assertEquals(List.of(new MapSpatialData.TriggerRegion("elder-home-exit",
            "exit_elder_home", MapSpatialData.TriggerMode.POSITION, "M01")), formalHome.triggers());
        var updatedHomeRegions = new HashMap<>(home.regions());
        assertEquals(Set.of(INDOOR_DOOR), updatedHomeRegions.put("exit_elder_home",
            com.valuetodays.rpgnext.core.event.GridRegion.tile("exit_elder_home", INDOOR_CROSS)).tiles());
        assertEquals(updatedHomeRegions, formalHome.regions());
        var formalActors = new HashMap<>(formalHome.actors());
        assertEquals(tile(3, 4), formalActors.remove("liuqinghe"));
        assertEquals(home.actors(), formalActors);
        for (int i = 0; i < home.tileLayers().size(); i++) {
            assertArrayEquals(home.tileLayers().get(i).data(), formalHome.tileLayers().get(i).data());
        }
        assertEquals(Set.of(OUTDOOR_DOOR), catalog.map("M01").regions().get("elder_home_door").tiles());
        assertEquals(Set.of(INDOOR_DOOR), catalog.map("M08").regions().get("exit_elder_home").tiles());
        assertTrue(village.triggers().contains(new MapSpatialData.TriggerRegion("elder-home-door",
            "elder_home_door", MapSpatialData.TriggerMode.POSITION, "M08")));
        assertEquals(List.of(new MapSpatialData.TriggerRegion("elder-home-exit",
            "exit_elder_home", MapSpatialData.TriggerMode.INTERACT, "M01")), home.triggers());
    }

    @Test
    void villageCandidateAddsOnlyStandaloneThreeByThreeHouseAndRelatedAnchors() throws Exception {
        var original = original();
        var candidate = village();
        var actors = new HashMap<>(candidate.actors());
        assertEquals(WAITING, actors.remove("elder"));
        var priorActors = new HashMap<>(original.actors());
        assertEquals(tile(11, 12), priorActors.remove("elder"));
        assertEquals(priorActors, actors);
        assertFalse(candidate.actors().containsValue(tile(11, 12)));
        assertEquals(candidate.actors().size(), new HashSet<>(candidate.actors().values()).size());
        var spawns = new HashMap<>(candidate.spawns());
        assertEquals(OUTDOOR_SPAWN, spawns.remove("from_elder_home"));
        assertEquals(original.spawns(), spawns);
        var regions = new HashMap<>(candidate.regions());
        assertEquals(Set.of(OUTDOOR_DOOR), regions.remove("elder_home_door").tiles());
        assertEquals(original.regions(), regions);
        var triggers = candidate.triggers().stream()
            .filter(trigger -> !trigger.regionId().equals("elder_home_door")).toList();
        assertEquals(original.triggers(), triggers);
        var collisions = candidate.objectLayers().get("Collision");
        var house = collisions.stream().filter(object -> object.name().equals("elder-home-building")).toList();
        assertEquals(1, house.size());
        assertEquals(96f, house.getFirst().width());
        assertEquals(96f, house.getFirst().height());
        assertEquals(original.objectLayers().get("Collision"),
            collisions.stream().filter(object -> !object.name().equals("elder-home-building")).toList());
        for (int y = 0; y < original.height(); y++) {
            for (int x = 0; x < original.width(); x++) {
                boolean footprint = x >= 11 && x <= 13 && y >= 8 && y <= 10;
                if (footprint) {
                    assertTrue(original.collision().isWalkable(tile(x, y)), "new house must occupy previously empty ground");
                }
                assertEquals(original.collision().isWalkable(tile(x, y)) && !footprint,
                    candidate.collision().isWalkable(tile(x, y)));
            }
        }
        for (int i = 0; i < original.tileLayers().size(); i++) {
            var layer = original.tileLayers().get(i);
            var expected = layer.data();
            if (layer.name().equals("Entities")) {
                for (int y = 8; y <= 10; y++) {
                    for (int x = 11; x <= 13; x++) {
                        int index = (original.height() - 1 - y) * original.width() + x;
                        assertEquals(0, expected[index], "standalone house cannot replace another building");
                        expected[index] = x == 11 && y == 9 ? 16 : 8;
                    }
                }
            }
            assertArrayEquals(expected, candidate.tileLayers().get(i).data(), layer.name());
        }
    }

    @Test
    void villageDoorAndWaitingNeighboursStayConnectedWithoutCrossingOccupiedTiles() throws Exception {
        var original = original();
        var village = village();
        var start = village.spawns().get("player");
        var occupied = new HashSet<>(village.actors().values());
        for (String actor : List.of("merchant", "porter")) {
            var anchor = original.actors().get(actor);
            assertEquals(anchor, village.actors().get(actor));
            var oldOccupied = new HashSet<>(original.actors().values());
            int reachable = 0;
            for (var pos : neighbours(anchor)) {
                if (distance(original, start, pos, oldOccupied) >= 0) {
                    reachable++;
                    assertReachable(village, start, pos, occupied);
                    assertReachable(village, pos, OUTDOOR_DOOR, occupied);
                    assertReachable(village, pos, tile(10, 6), occupied);
                }
            }
            assertTrue(reachable > 0, actor);
        }
        for (var source : List.of(start, village.spawns().get("from_pharmacy"),
            village.spawns().get("from_inn"), village.spawns().get("from_m04"))) {
            assertReachable(village, source, OUTDOOR_DOOR, occupied);
            for (var pos : neighbours(WAITING)) {
                assertReachable(village, source, pos, occupied);
            }
        }
        assertEquals(11, manhattan(village.actors().get("merchant"), WAITING));
        assertTrue(manhattan(village.actors().get("merchant"), WAITING)
            > manhattan(original.actors().get("merchant"), original.actors().get("elder")));
    }

    @Test
    void indoorFurnitureBlocksMovementAndEveryRequiredStationIsAccessible() throws Exception {
        var home = home();
        assertEquals(java.util.Map.of("elder", INDOOR_ELDER), home.actors());
        assertEquals(java.util.Map.of("player", INDOOR_SPAWN), home.spawns());
        for (int y = 0; y < home.height(); y++) {
            for (int x = 0; x < home.width(); x++) {
                boolean wall = x == 0 || x == 7 || y == 0 || y == 6;
                boolean furniture = (y >= 4 && y <= 5 && (x == 2 || x == 5)) || (x == 6 && y == 5);
                assertEquals(!wall && !furniture, home.collision().isWalkable(tile(x, y)),
                    "M08 " + tile(x, y));
            }
        }
        var occupied = Set.of(INDOOR_ELDER);
        for (var target : neighbours(INDOOR_ELDER)) {
            assertReachable(home, INDOOR_SPAWN, target, occupied);
        }
        for (var target : List.of(INDOOR_CROSS, tile(2, 3), tile(5, 3), tile(6, 4), tile(3, 4))) {
            assertReachable(home, INDOOR_SPAWN, target, occupied);
        }
        assertNotEquals(INDOOR_CROSS, INDOOR_SPAWN);
        assertFalse(home.collision().isWalkable(INDOOR_DOOR));
        assertEquals(1, manhattan(INDOOR_CROSS, INDOOR_DOOR));
        assertFalse(home.regions().get("exit_elder_home").contains(INDOOR_SPAWN));
    }

    @Test
    void deliveryStagingAndBothNpcRoutesDoNotConflictWithFixedScenePositions() throws Exception {
        var village = village();
        var home = home();
        var player = tile(10, 6);
        var companion = tile(11, 6);
        assertEquals(1, manhattan(player, WAITING));
        assertEquals(1, manhattan(player, companion));
        var occupied = new HashSet<>(village.actors().values());
        assertReachable(village, village.spawns().get("player"), player, occupied);
        assertReachable(village, village.spawns().get("player"), companion, occupied);
        occupied.remove(WAITING);
        occupied.add(player);
        occupied.add(companion);
        assertRoute(village, List.of(WAITING, tile(10, 8), OUTDOOR_DOOR), occupied);
        assertNotEquals(OUTDOOR_DOOR, OUTDOOR_SPAWN);
        assertFalse(village.regions().get("elder_home_door").contains(OUTDOOR_SPAWN));
        // Separate arrival and route cells; transient occupancy still needs runtime retry in F08.02.
        var indoorRoute = List.of(INDOOR_CROSS, tile(2, 2), tile(3, 2), tile(4, 2), INDOOR_ELDER);
        assertRoute(home, indoorRoute, Set.of(INDOOR_SPAWN, tile(4, 4), tile(3, 4)));
        assertReachable(home, INDOOR_SPAWN, tile(4, 4), Set.of(INDOOR_ELDER));
        assertReachable(home, INDOOR_SPAWN, tile(3, 4), Set.of(INDOOR_ELDER));
        assertFalse(List.of(WAITING, tile(10, 8), OUTDOOR_DOOR).contains(OUTDOOR_SPAWN));
        assertEquals(2, manhattan(INDOOR_SPAWN, INDOOR_DOOR));
    }

    private static int manhattan(TilePosition a, TilePosition b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private static List<TilePosition> neighbours(TilePosition at) {
        return OFFSETS.stream().map(offset -> tile(at.x() + offset.x(), at.y() + offset.y())).toList();
    }

    private static void assertRoute(TiledBlockoutMap map, List<TilePosition> route, Set<TilePosition> occupied) {
        for (int i = 0; i < route.size(); i++) {
            var pos = route.get(i);
            assertTrue(map.collision().isWalkable(pos), map.id() + "/" + pos);
            assertFalse(occupied.contains(pos), map.id() + "/" + pos);
            if (i > 0) {
                assertEquals(1, manhattan(route.get(i - 1), pos));
            }
        }
    }

    private static void assertReachable(TiledBlockoutMap map, TilePosition start, TilePosition end,
                                        Set<TilePosition> occupied) {
        assertTrue(distance(map, start, end, occupied) >= 0, map.id() + ": " + start + " -> " + end);
    }

    private static int distance(TiledBlockoutMap map, TilePosition start, TilePosition end,
                                Set<TilePosition> occupied) {
        if (!map.collision().isWalkable(start) || !map.collision().isWalkable(end)
            || occupied.contains(start) || occupied.contains(end)) {
            return -1;
        }
        var queue = new ArrayDeque<TilePosition>();
        var distances = new HashMap<TilePosition, Integer>();
        queue.add(start);
        distances.put(start, 0);
        while (!queue.isEmpty()) {
            var at = queue.removeFirst();
            if (at.equals(end)) {
                return distances.get(at);
            }
            for (var next : neighbours(at)) {
                if (map.collision().isWalkable(next) && !occupied.contains(next) && !distances.containsKey(next)) {
                    distances.put(next, distances.get(at) + 1);
                    queue.addLast(next);
                }
            }
        }
        return -1;
    }
}
