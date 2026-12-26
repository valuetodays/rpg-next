package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonValue;
import com.valuetodays.rpgnext.core.TileMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Read-only horizontal visual seams. No session, actors, objects, events or collision
 * are instantiated for a neighbour. Coordinates are in bottom-up engine tiles.
 */
final class NeighborMapProjection {
    enum Side { WEST, EAST }

    private static final Set<String> STATIC_LAYERS =
        Set.of("Ground", "Ground Decoration", "Entities", "Foreground");

    record Reference(String mapId, int offsetY) {
        static Reference optional(JsonValue root, Side side) {
            String key = side == Side.EAST ? "visualEastNeighbor" : "visualWestNeighbor";
            JsonValue props = root.get("properties");
            String value = null;
            if (props != null) {
                for (JsonValue prop = props.child; prop != null; prop = prop.next) {
                    if (!key.equals(prop.getString("name", ""))) {
                        continue;
                    }
                    if (value != null || !prop.has("value") || !prop.get("value").isString()) {
                        throw new IllegalArgumentException("Invalid or duplicate visual seam: " + key);
                    }
                    value = prop.getString("value");
                    if (!value.matches("[A-Za-z0-9_.-]+,-?[0-9]{1,9}")) {
                        throw new IllegalArgumentException("Expected mapId,offsetY for " + key);
                    }
                }
            }
            if (value == null) {
                return null;
            }
            String[] parts = value.split(",");
            return new Reference(parts[0], Integer.parseInt(parts[1]));
        }
    }

    record Tile(TiledBlockoutMap map, int gid, float x, float y) {}
    record Limits(float min, float max) {
        float clamp(float x) {
            return Math.max(min, Math.min(max, x));
        }
    }

    private record Edge(Side side, TiledBlockoutMap map, float x, float y) {
        boolean covers(float centerY, float viewHeight) {
            float half = viewHeight / 2f;
            return centerY - half >= y && centerY + half <= y + map.height() * (float) map.tileWidth();
        }

        float width() {
            return map.width() * (float) map.tileWidth();
        }
    }

    private final List<Edge> edges;

    private NeighborMapProjection(List<Edge> edges) {
        this.edges = List.copyOf(edges);
    }

    static NeighborMapProjection forMap(TiledBlockoutMap current, Map<String, TiledBlockoutMap> maps) {
        var edges = new ArrayList<Edge>();
        for (Side side : Side.values()) {
            Reference reference = current.visualNeighbor(side);
            if (reference == null) {
                continue;
            }
            var neighbor = maps.get(reference.mapId());
            if (neighbor == null || neighbor == current || current.tileWidth() != neighbor.tileWidth()) {
                throw new IllegalArgumentException("Invalid visual neighbour: " + current.id() + "/" + side);
            }
            Side opposite = side == Side.EAST ? Side.WEST : Side.EAST;
            Reference reciprocal = neighbor.visualNeighbor(opposite);
            if (reciprocal == null || !reciprocal.mapId().equals(current.id())
                || reciprocal.offsetY() != -(long) reference.offsetY()) {
                throw new IllegalArgumentException("Visual seam must be reciprocal: " + current.id() + "/" + side);
            }
            long y = reference.offsetY();
            long overlap = Math.min(current.height(), y + neighbor.height()) - Math.max(0, y);
            if (overlap <= 0) {
                throw new IllegalArgumentException("Visual seam has no vertical overlap: " + current.id() + "/" + side);
            }
            float x = (side == Side.EAST ? current.width() : -neighbor.width()) * (float) current.tileWidth();
            edges.add(new Edge(side, neighbor, x, reference.offsetY() * (float) current.tileWidth()));
        }
        return new NeighborMapProjection(edges);
    }

    boolean active() {
        return !edges.isEmpty();
    }

    /**
     * Extend the permitted camera center toward an opted-in edge only when the
     * full vertical viewport is covered by the neighbour. Half a viewport is the
     * maximum possible reveal, even on a fractional tile or with a camera shake.
     */
    Limits limits(TileMap grid, float centerY, float viewWidth, float viewHeight) {
        float half = viewWidth / 2f;
        float world = grid.worldWidth();
        if (world <= viewWidth) {
            return new Limits(world / 2f, world / 2f);
        }
        float min = half;
        float max = world - half;
        for (Edge edge : edges) {
            if (!edge.covers(centerY, viewHeight)) {
                continue;
            }
            float extent = Math.min(half, edge.width());
            if (edge.side() == Side.WEST) {
                min -= extent;
            } else {
                max += extent;
            }
        }
        return new Limits(min, max);
    }

    float targetX(TileMap grid, float playerX, float centerY, float viewWidth, float viewHeight) {
        Limits limits = limits(grid, centerY, viewWidth, viewHeight);
        float half = viewWidth / 2f;
        float target = playerX;
        if (limits.min() < half) {
            target -= Math.max(0, half - playerX);
        }
        if (limits.max() > grid.worldWidth() - half) {
            target += Math.max(0, half - (grid.worldWidth() - playerX));
        }
        return limits.clamp(target);
    }

    /** Tiles intersecting the actual camera; the orthographic clip volume clips the last partial tile. */
    List<Tile> visibleTiles(TileMap grid, float centerX, float centerY, float viewWidth, float viewHeight) {
        if (edges.isEmpty()) {
            return List.of();
        }
        var tiles = new ArrayList<Tile>();
        float left = centerX - viewWidth / 2f;
        float right = centerX + viewWidth / 2f;
        float bottom = centerY - viewHeight / 2f;
        float top = centerY + viewHeight / 2f;
        for (Edge edge : edges) {
            if (!edge.covers(centerY, viewHeight)) {
                continue;
            }
            // The adjacent strip is distinct from current terrain. A caller must
            // use the constrained camera; reject rather than draw beyond half.
            if (edge.side() == Side.WEST && centerX < 0
                || edge.side() == Side.EAST && centerX > grid.worldWidth()) {
                continue;
            }
            float size = edge.map().tileWidth();
            int x0 = clampIndex((int) Math.floor((left - edge.x()) / size), edge.map().width());
            int x1 = clampIndex((int) Math.ceil((right - edge.x()) / size), edge.map().width());
            int y0 = clampIndex((int) Math.floor((bottom - edge.y()) / size), edge.map().height());
            int y1 = clampIndex((int) Math.ceil((top - edge.y()) / size), edge.map().height());
            for (var layer : edge.map().tileLayers()) {
                if (!STATIC_LAYERS.contains(layer.name())) {
                    continue;
                }
                for (int y = y0; y < y1; y++) {
                    int row = edge.map().height() - 1 - y;
                    for (int x = x0; x < x1; x++) {
                        int gid = layer.gidAt(row * edge.map().width() + x);
                        if (gid > 0) {
                            tiles.add(new Tile(edge.map(), gid, edge.x() + x * size, edge.y() + y * size));
                        }
                    }
                }
            }
        }
        return List.copyOf(tiles);
    }

    private static int clampIndex(int value, int count) {
        return Math.max(0, Math.min(count, value));
    }
}
