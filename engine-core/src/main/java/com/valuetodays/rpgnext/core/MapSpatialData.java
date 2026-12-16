package com.valuetodays.rpgnext.core;

import com.valuetodays.rpgnext.core.event.GridRegion;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable, presentation-independent spatial data for one authored map.
 *
 * <p>Tile geometry, collision, spawn points, actor anchors and trigger regions
 * are authored in the map source. Story conditions and actions remain outside
 * this model.</p>
 */
public record MapSpatialData(String id, CollisionMap collision,
                             Map<String, TilePosition> spawnPoints,
                             Map<String, TilePosition> actorAnchors,
                             Map<String, GridRegion> regions,
                             List<TriggerRegion> triggers) {
    public static final String PLAYER_SPAWN_ID = "player";

    public enum TriggerMode {
        POSITION,
        INTERACT
    }

    /** Spatial activation metadata; it does not contain a story action. */
    public record TriggerRegion(String objectName, String regionId, TriggerMode mode,
                                String targetMapId) {
        public TriggerRegion {
            requireNonBlank(objectName, "trigger object name");
            requireNonBlank(regionId, "trigger region ID");
            Objects.requireNonNull(mode);
            if (targetMapId != null) {
                requireNonBlank(targetMapId, "target map ID");
            }
        }
    }

    public MapSpatialData {
        requireNonBlank(id, "map ID");
        Objects.requireNonNull(collision);
        spawnPoints = Map.copyOf(spawnPoints);
        actorAnchors = Map.copyOf(actorAnchors);
        regions = Map.copyOf(regions);
        triggers = List.copyOf(triggers);

        if (!spawnPoints.containsKey(PLAYER_SPAWN_ID)) {
            throw new IllegalArgumentException("Missing player spawn: " + id);
        }

        for (var entry : spawnPoints.entrySet()) {
            requireNonBlank(entry.getKey(), "spawn point name");
            if (!collision.isWalkable(entry.getValue())) {
                throw new IllegalArgumentException("Spawn point is blocked or outside map: "
                    + id + "/" + entry.getKey());
            }
        }
        for (var entry : actorAnchors.entrySet()) {
            requireNonBlank(entry.getKey(), "actor anchor name");
            if (!collision.isWalkable(entry.getValue())) {
                throw new IllegalArgumentException("Actor anchor is blocked or outside map: "
                    + id + "/" + entry.getKey());
            }
        }
        for (var entry : regions.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Region key mismatch: " + entry.getKey());
            }
            for (var tile : entry.getValue().tiles()) {
                if (!collision.grid().contains(tile.x(), tile.y())) {
                    throw new IllegalArgumentException("Region outside map: " + id + "/" + entry.getKey());
                }
            }
        }

        var objectNames = new HashSet<String>();
        var regionMetadata = new HashMap<String, TriggerRegion>();
        for (var trigger : triggers) {
            if (!objectNames.add(trigger.objectName())) {
                throw new IllegalArgumentException("Duplicate trigger object: "
                    + id + "/" + trigger.objectName());
            }
            if (!regions.containsKey(trigger.regionId())) {
                throw new IllegalArgumentException("Trigger references unknown region: "
                    + id + "/" + trigger.regionId());
            }
            var previous = regionMetadata.putIfAbsent(trigger.regionId(), trigger);
            if (previous != null && (previous.mode() != trigger.mode()
                || !Objects.equals(previous.targetMapId(), trigger.targetMapId()))) {
                throw new IllegalArgumentException("Conflicting trigger metadata for region: "
                    + id + "/" + trigger.regionId());
            }
        }
    }

    public TileMap grid() {
        return collision.grid();
    }

    public TilePosition defaultSpawn() {
        return spawnPoints.get(PLAYER_SPAWN_ID);
    }

    public TilePosition spawnPoint(String name) {
        TilePosition spawn = spawnPoints.get(name);
        if (spawn == null) {
            throw new IllegalArgumentException("Unknown spawn point: " + id + "/" + name);
        }
        return spawn;
    }

    public TilePosition actorAnchor(String name) {
        TilePosition anchor = actorAnchors.get(name);
        if (anchor == null) {
            throw new IllegalArgumentException("Unknown actor anchor: " + id + "/" + name);
        }
        return anchor;
    }

    private static void requireNonBlank(String value, String description) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Blank " + description);
        }
    }
}
