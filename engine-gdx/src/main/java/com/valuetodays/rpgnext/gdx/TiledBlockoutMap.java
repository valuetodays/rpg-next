package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.MapSpatialData;
import com.valuetodays.rpgnext.core.event.GridRegion;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Small, strict reader for the finite orthogonal JSON maps used by the chapter-one blockout. */
final class TiledBlockoutMap {
    record TileLayer(String name, int[] data) {
        TileLayer {
            data = data.clone();
        }

        @Override
        public int[] data() {
            return data.clone();
        }

        int gidAt(int index) {
            return data[index];
        }
    }

    record MapObject(String name, String type, float x, float y, float width, float height,
                     boolean point, Map<String, String> properties) {
        MapObject {
            properties = Map.copyOf(properties);
        }
    }

    private final String id;
    private final String displayName;
    private final int width;
    private final int height;
    private final int tileWidth;
    private final int firstGid;
    private final String tilesetSource;
    private final List<TileLayer> tileLayers;
    private final Map<String, List<MapObject>> objectLayers;
    private final CollisionMap collision;
    private final Map<String, TilePosition> spawns;
    private final Map<String, TilePosition> actors;
    private final Map<String, GridRegion> regions;
    private final List<MapSpatialData.TriggerRegion> triggers;
    private final NeighborMapProjection.Reference visualWest;
    private final NeighborMapProjection.Reference visualEast;

    private TiledBlockoutMap(String id, String displayName, int width, int height, int tileWidth,
                             int firstGid, String tilesetSource, List<TileLayer> tileLayers,
                             Map<String, List<MapObject>> objectLayers, CollisionMap collision,
                             Map<String, TilePosition> spawns, Map<String, TilePosition> actors,
                             Map<String, GridRegion> regions, List<MapSpatialData.TriggerRegion> triggers,
                             NeighborMapProjection.Reference visualWest, NeighborMapProjection.Reference visualEast) {
        this.id = id;
        this.displayName = displayName;
        this.width = width;
        this.height = height;
        this.tileWidth = tileWidth;
        this.firstGid = firstGid;
        this.tilesetSource = tilesetSource;
        this.tileLayers = List.copyOf(tileLayers);
        var copiedObjects = new LinkedHashMap<String, List<MapObject>>();
        objectLayers.forEach((name, objects) -> copiedObjects.put(name, List.copyOf(objects)));
        this.objectLayers = Map.copyOf(copiedObjects);
        this.collision = collision;
        this.spawns = Map.copyOf(spawns);
        this.actors = Map.copyOf(actors);
        this.regions = Map.copyOf(regions);
        this.triggers = List.copyOf(triggers);
        this.visualWest = visualWest;
        this.visualEast = visualEast;
    }

    static TiledBlockoutMap load(InputStream input) throws IOException {
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return parse(new JsonReader().parse(reader));
        }
    }

    private static TiledBlockoutMap parse(JsonValue root) {
        if (!"map".equals(root.getString("type", ""))) {
            throw new IllegalArgumentException("Expected a Tiled map");
        }
        if (!"orthogonal".equals(root.getString("orientation", "")) || root.getBoolean("infinite", false)) {
            throw new IllegalArgumentException("Only finite orthogonal Tiled maps are supported");
        }
        int width = root.getInt("width");
        int height = root.getInt("height");
        int tileWidth = root.getInt("tilewidth");
        int tileHeight = root.getInt("tileheight");
        if (width <= 0 || height <= 0 || tileWidth <= 0 || tileWidth != tileHeight) {
            throw new IllegalArgumentException("Invalid or non-square Tiled map dimensions");
        }
        String id = property(root, "mapId");
        String displayName = property(root, "displayName");

        JsonValue tilesets = root.get("tilesets");
        if (tilesets == null || tilesets.size != 1) {
            throw new IllegalArgumentException("A blockout map must reference exactly one external tileset");
        }
        JsonValue tileset = tilesets.get(0);
        int firstGid = tileset.getInt("firstgid");
        String tilesetSource = tileset.getString("source");
        if (firstGid <= 0 || !tilesetSource.endsWith(".tsj")) {
            throw new IllegalArgumentException("Invalid blockout tileset reference");
        }

        var tileLayers = new ArrayList<TileLayer>();
        var objectLayers = new LinkedHashMap<String, List<MapObject>>();
        var blocked = new HashSet<TilePosition>();
        var regionTiles = new HashMap<String, Set<TilePosition>>();
        var triggers = new ArrayList<MapSpatialData.TriggerRegion>();
        var spawns = new HashMap<String, TilePosition>();
        var actors = new HashMap<String, TilePosition>();
        var layerNames = new HashSet<String>();

        JsonValue layers = root.get("layers");
        if (layers == null) {
            throw new IllegalArgumentException("Missing Tiled layers");
        }
        for (JsonValue layer = layers.child; layer != null; layer = layer.next) {
            String name = layer.getString("name");
            if (!layerNames.add(name)) {
                throw new IllegalArgumentException("Duplicate Tiled layer: " + name);
            }
            String type = layer.getString("type");
            if ("tilelayer".equals(type)) {
                int layerWidth = layer.getInt("width");
                int layerHeight = layer.getInt("height");
                JsonValue data = layer.get("data");
                if (layerWidth != width || layerHeight != height || data == null || data.size != width * height) {
                    throw new IllegalArgumentException("Invalid tile layer dimensions or data: " + name);
                }
                int[] gids = new int[data.size];
                for (int i = 0; i < data.size; i++) {
                    gids[i] = data.get(i).asInt();
                    if (gids[i] < 0) {
                        throw new IllegalArgumentException("Negative tile GID in layer: " + name);
                    }
                }
                tileLayers.add(new TileLayer(name, gids));
            } else if ("objectgroup".equals(type)) {
                var objects = new ArrayList<MapObject>();
                JsonValue sourceObjects = layer.get("objects");
                if (sourceObjects != null) {
                    for (JsonValue object = sourceObjects.child; object != null; object = object.next) {
                        objects.add(readObject(object));
                    }
                }
                objectLayers.put(name, objects);
                switch (name) {
                    case "Collision" -> {
                        for (var object : objects) {
                            blocked.addAll(rectangleTiles(object, width, height, tileWidth));
                        }
                    }
                    case "Triggers" -> {
                        for (var object : objects) {
                            String regionId = object.properties().get("regionId");
                            if (regionId == null || regionId.isBlank()) {
                                throw new IllegalArgumentException("Trigger is missing regionId: " + object.name());
                            }
                            regionTiles.computeIfAbsent(regionId, ignored -> new HashSet<>())
                                .addAll(rectangleTiles(object, width, height, tileWidth));
                            String interaction = object.properties().get("interaction");
                            MapSpatialData.TriggerMode mode;
                            if (interaction == null) {
                                mode = MapSpatialData.TriggerMode.POSITION;
                            } else if ("INTERACT".equals(interaction)) {
                                mode = MapSpatialData.TriggerMode.INTERACT;
                            } else {
                                throw new IllegalArgumentException("Unsupported trigger interaction: "
                                    + object.name() + "/" + interaction);
                            }
                            triggers.add(new MapSpatialData.TriggerRegion(object.name(), regionId, mode,
                                object.properties().get("targetMap")));
                        }
                    }
                    case "SpawnPoints" -> {
                        for (var object : objects) {
                            putUnique(spawns, object.name(), pointTile(object, width, height, tileWidth));
                        }
                    }
                    case "Actors" -> {
                        for (var object : objects) {
                            putUnique(actors, object.name(), pointTile(object, width, height, tileWidth));
                        }
                    }
                    default -> {
                    }
                }
            } else {
                throw new IllegalArgumentException("Unsupported Tiled layer type: " + type);
            }
        }

        for (String required : List.of("Ground", "Ground Decoration", "Entities", "Foreground")) {
            if (tileLayers.stream().noneMatch(layer -> layer.name().equals(required))) {
                throw new IllegalArgumentException("Missing visual layer: " + required);
            }
        }
        for (String required : List.of("Collision", "Triggers", "SpawnPoints", "Actors")) {
            if (!objectLayers.containsKey(required)) {
                throw new IllegalArgumentException("Missing object layer: " + required);
            }
        }

        var grid = new TileMap(width, height, tileWidth);
        var collision = new CollisionMap(grid, blocked);
        TilePosition spawn = spawns.get("player");
        if (spawn == null || !collision.isWalkable(spawn)) {
            throw new IllegalArgumentException("Player spawn is missing or blocked: " + id);
        }
        for (var entry : spawns.entrySet()) {
            if (!collision.isWalkable(entry.getValue())) {
                throw new IllegalArgumentException("Spawn is blocked or outside map: " + entry.getKey());
            }
        }
        for (var entry : actors.entrySet()) {
            if (!collision.isWalkable(entry.getValue())) {
                throw new IllegalArgumentException("Actor spawn is blocked or outside map: " + entry.getKey());
            }
        }

        var regions = new HashMap<String, GridRegion>();
        regionTiles.forEach((regionId, tiles) -> regions.put(regionId, new GridRegion(regionId, tiles)));
        return new TiledBlockoutMap(id, displayName, width, height, tileWidth, firstGid, tilesetSource,
            tileLayers, objectLayers, collision, spawns, actors, regions, triggers,
            NeighborMapProjection.Reference.optional(root, NeighborMapProjection.Side.WEST),
            NeighborMapProjection.Reference.optional(root, NeighborMapProjection.Side.EAST));
    }

    private static MapObject readObject(JsonValue object) {
        String name = object.getString("name", "");
        String type = object.getString("class", object.getString("type", ""));
        boolean point = object.getBoolean("point", false);
        var properties = new HashMap<String, String>();
        JsonValue source = object.get("properties");
        if (source != null) {
            for (JsonValue property = source.child; property != null; property = property.next) {
                JsonValue value = property.get("value");
                if (value != null) {
                    properties.put(property.getString("name"), value.asString());
                }
            }
        }
        return new MapObject(name, type, object.getFloat("x"), object.getFloat("y"),
            object.getFloat("width", 0), object.getFloat("height", 0), point, properties);
    }

    private static Set<TilePosition> rectangleTiles(MapObject object, int mapWidth, int mapHeight, int tileSize) {
        if (object.point() || object.width() <= 0 || object.height() <= 0) {
            throw new IllegalArgumentException("Expected a non-empty rectangle object: " + object.name());
        }
        int left = aligned(object.x(), tileSize);
        int top = aligned(object.y(), tileSize);
        int columns = aligned(object.width(), tileSize);
        int rows = aligned(object.height(), tileSize);
        if (left < 0 || top < 0 || left + columns > mapWidth || top + rows > mapHeight) {
            throw new IllegalArgumentException("Rectangle outside map: " + object.name());
        }
        var tiles = new HashSet<TilePosition>();
        for (int row = top; row < top + rows; row++) {
            int engineY = mapHeight - 1 - row;
            for (int x = left; x < left + columns; x++) {
                tiles.add(new TilePosition(x, engineY));
            }
        }
        return tiles;
    }

    private static TilePosition pointTile(MapObject object, int mapWidth, int mapHeight, int tileSize) {
        if (!object.point()) {
            throw new IllegalArgumentException("Expected a point object: " + object.name());
        }
        int x = (int) Math.floor(object.x() / tileSize);
        int row = (int) Math.floor(object.y() / tileSize);
        int y = mapHeight - 1 - row;
        if (x < 0 || y < 0 || x >= mapWidth || y >= mapHeight) {
            throw new IllegalArgumentException("Point outside map: " + object.name());
        }
        return new TilePosition(x, y);
    }

    private static int aligned(float value, int tileSize) {
        float tiles = value / tileSize;
        int rounded = Math.round(tiles);
        if (Math.abs(tiles - rounded) > 0.001f) {
            throw new IllegalArgumentException("Tiled rectangle is not aligned to tile boundaries");
        }
        return rounded;
    }

    private static void putUnique(Map<String, TilePosition> target, String id, TilePosition position) {
        if (id.isBlank() || target.putIfAbsent(id, position) != null) {
            throw new IllegalArgumentException("Missing or duplicate map object name: " + id);
        }
    }

    private static String property(JsonValue object, String name) {
        JsonValue properties = object.get("properties");
        if (properties != null) {
            for (JsonValue property = properties.child; property != null; property = property.next) {
                if (name.equals(property.getString("name", ""))) {
                    JsonValue value = property.get("value");
                    if (value != null) {
                        return value.asString();
                    }
                }
            }
        }
        throw new IllegalArgumentException("Missing Tiled map property: " + name);
    }

    String id() { return id; }
    String displayName() { return displayName; }
    int width() { return width; }
    int height() { return height; }
    int tileWidth() { return tileWidth; }
    int firstGid() { return firstGid; }
    String tilesetSource() { return tilesetSource; }
    List<TileLayer> tileLayers() { return tileLayers; }
    Map<String, List<MapObject>> objectLayers() { return objectLayers; }
    CollisionMap collision() { return collision; }
    Map<String, TilePosition> spawns() { return spawns; }
    Map<String, TilePosition> actors() { return actors; }
    Map<String, GridRegion> regions() { return regions; }
    List<MapSpatialData.TriggerRegion> triggers() { return triggers; }

    NeighborMapProjection.Reference visualNeighbor(NeighborMapProjection.Side side) {
        return side == NeighborMapProjection.Side.WEST ? visualWest : visualEast;
    }

    MapSpatialData spatialData() {
        return new MapSpatialData(id, collision, spawns, actors, regions, triggers);
    }
}
