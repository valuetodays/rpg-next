package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.MapSpatialCatalog;
import com.valuetodays.rpgnext.core.MapSpatialData;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Loads manifest-selected Tiled maps and validates their spatial links. */
final class ChapterOneTiledMaps {
    private final Map<String, TiledBlockoutMap> maps;
    private final MapSpatialCatalog spatialCatalog;
    private final Map<String, NeighborMapProjection> neighbors;

    private ChapterOneTiledMaps(Map<String, TiledBlockoutMap> maps,
                                MapSpatialCatalog spatialCatalog) {
        this.maps = Map.copyOf(maps);
        this.spatialCatalog = Objects.requireNonNull(spatialCatalog);
        var projections = new LinkedHashMap<String, NeighborMapProjection>();
        maps.values().forEach(map -> projections.put(map.id(), NeighborMapProjection.forMap(map, maps)));
        this.neighbors = Map.copyOf(projections);
    }

    static ChapterOneTiledMaps load() throws IOException {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = ChapterOneTiledMaps.class.getClassLoader();
        }
        return load(loader);
    }

    static ChapterOneTiledMaps load(ClassLoader loader) throws IOException {
        var source = StoryContentBundle.bundled(loader);
        return load(StoryContentBundle.manifest(source).maps(), source);
    }

    static ChapterOneTiledMaps load(Map<String, String> resources, StoryContentBundle.Source source) throws IOException {
        var maps = new LinkedHashMap<String, TiledBlockoutMap>();
        for (var resource : resources.entrySet()) {
            TiledBlockoutMap map;
            try (InputStream input = source.open(resource.getValue())) {
                map = TiledBlockoutMap.load(input);
            }
            if (!resource.getKey().equals(map.id())) {
                throw new IllegalArgumentException("Tiled map ID mismatch for " + resource.getValue()
                    + ": expected " + resource.getKey() + ", got " + map.id());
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

    NeighborMapProjection neighbors(String id) {
        return neighbors.get(map(id).id());
    }

    MapSpatialCatalog spatialCatalog() {
        return spatialCatalog;
    }
}
