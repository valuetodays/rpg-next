package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.MapSpatialCatalog;
import com.valuetodays.rpgnext.core.MapSpatialData;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Loads the five first-chapter Tiled maps and validates their spatial links. */
final class ChapterOneTiledMaps {
    private record Resource(String mapId, String path) {}

    private static final List<Resource> RESOURCES = List.of(
        new Resource("M01", "maps/chapter-01/m01-qingxi-village.tmj"),
        new Resource("M02", "maps/chapter-01/m02-linxi-inn.tmj"),
        new Resource("M03", "maps/chapter-01/m03-pharmacy.tmj"),
        new Resource("M04", "maps/chapter-01/m04-east-bank.tmj"),
        new Resource("M05", "maps/chapter-01/m05-old-warehouse.tmj"));

    private final Map<String, TiledBlockoutMap> maps;
    private final MapSpatialCatalog spatialCatalog;

    private ChapterOneTiledMaps(Map<String, TiledBlockoutMap> maps,
                                MapSpatialCatalog spatialCatalog) {
        this.maps = Map.copyOf(maps);
        this.spatialCatalog = Objects.requireNonNull(spatialCatalog);
    }

    static ChapterOneTiledMaps load() throws IOException {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = ChapterOneTiledMaps.class.getClassLoader();
        }
        return load(loader);
    }

    static ChapterOneTiledMaps load(ClassLoader loader) throws IOException {
        Objects.requireNonNull(loader);
        var maps = new LinkedHashMap<String, TiledBlockoutMap>();
        for (var resource : RESOURCES) {
            TiledBlockoutMap map;
            try (InputStream input = loader.getResourceAsStream(resource.path())) {
                if (input == null) {
                    throw new IOException("Missing chapter-one Tiled map: " + resource.path());
                }
                map = TiledBlockoutMap.load(input);
            }
            if (!resource.mapId().equals(map.id())) {
                throw new IllegalArgumentException("Tiled map ID mismatch for " + resource.path()
                    + ": expected " + resource.mapId() + ", got " + map.id());
            }
            if (maps.putIfAbsent(map.id(), map) != null) {
                throw new IllegalArgumentException("Duplicate chapter-one map ID: " + map.id());
            }
        }

        var spatialMaps = new LinkedHashMap<String, MapSpatialData>();
        for (var entry : maps.entrySet()) {
            spatialMaps.put(entry.getKey(), entry.getValue().spatialData());
        }
        return new ChapterOneTiledMaps(maps, new MapSpatialCatalog(spatialMaps));
    }

    TiledBlockoutMap map(String id) {
        TiledBlockoutMap map = maps.get(id);
        if (map == null) {
            throw new IllegalArgumentException("Unknown chapter-one Tiled map: " + id);
        }
        return map;
    }

    Map<String, TiledBlockoutMap> maps() {
        return maps;
    }

    MapSpatialCatalog spatialCatalog() {
        return spatialCatalog;
    }
}
