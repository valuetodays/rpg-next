package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Immutable map definition; runtime state is deliberately not stored here. */
public record EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                       Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                       List<EventDefinition> events) {
    public static final String PLAYER_ID = "player";

    public EventMap {
        requireId(id);
        Objects.requireNonNull(collision);
        Objects.requireNonNull(defaultSpawn);
        npcSpawns = Map.copyOf(npcSpawns);
        regions = Map.copyOf(regions);
        events = List.copyOf(events);
        var occupied = new HashSet<TilePosition>();
        if (!collision.isWalkable(defaultSpawn)) {
            throw new IllegalArgumentException("Invalid default spawn");
        }
        occupied.add(defaultSpawn);
        for (var entry : npcSpawns.entrySet()) {
            requireId(entry.getKey());
            if (PLAYER_ID.equals(entry.getKey()) || !collision.isWalkable(entry.getValue())
                || !occupied.add(entry.getValue())) {
                throw new IllegalArgumentException("Invalid NPC spawn: " + entry.getKey());
            }
        }
        for (var entry : regions.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Region key mismatch");
            }
            for (var tile : entry.getValue().tiles()) {
                if (!collision.grid().contains(tile.x(), tile.y())) {
                    throw new IllegalArgumentException("Region outside map: " + entry.getKey());
                }
            }
        }
        var ids = new HashSet<String>();
        for (var event : events) {
            if (!ids.add(event.id())) {
                throw new IllegalArgumentException("Duplicate event: " + event.id());
            }
            for (var trigger : event.triggers()) {
                switch (trigger) {
                    case PositionTrigger t -> requireRegion(regions, t.regionId());
                    case RegionInteraction t -> requireRegion(regions, t.regionId());
                    case ActorInteraction t -> {
                        if (!PLAYER_ID.equals(t.actorId()) && !npcSpawns.containsKey(t.actorId())) {
                            throw new IllegalArgumentException("Unknown actor: " + t.actorId());
                        }
                    }
                }
            }
            for (var condition : event.conditions()) {
                if (condition instanceof ActorInRegion c) {
                    requireRegion(regions, c.regionId());
                }
            }
        }
    }

    private static void requireRegion(Map<String, GridRegion> regions, String id) {
        if (!regions.containsKey(id)) {
            throw new IllegalArgumentException("Unknown region: " + id);
        }
    }

    public Map<String, TilePosition> initialPositions(TilePosition playerSpawn) {
        Objects.requireNonNull(playerSpawn);
        if (!collision.isWalkable(playerSpawn) || npcSpawns.containsValue(playerSpawn)) {
            throw new IllegalArgumentException("Invalid player spawn: " + playerSpawn);
        }
        var positions = new HashMap<>(npcSpawns);
        positions.put(PLAYER_ID, playerSpawn);
        return Map.copyOf(positions);
    }
}
