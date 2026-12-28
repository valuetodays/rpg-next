package com.valuetodays.rpgnext.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/** Immutable map-local definitions; current state is always read from the caller's flags. */
public final class DynamicObstacles {
    public static final int MAX_GROUPS = 64;
    public static final int MAX_TILES_PER_GROUP = 64;

    public record Group(String id, List<TilePosition> tiles, String flag, boolean blockedWhen) {
        public Group {
            if (id == null || id.isBlank() || flag == null || flag.isBlank()) {
                throw new IllegalArgumentException("Blank obstacle or flag identifier");
            }
            tiles = List.copyOf(tiles);
            if (tiles.isEmpty() || tiles.size() > MAX_TILES_PER_GROUP
                || new HashSet<>(tiles).size() != tiles.size()) {
                throw new IllegalArgumentException("Invalid obstacle tiles: " + id);
            }
        }

        public boolean blocked(Predicate<String> flags) {
            return flags.test(flag) == blockedWhen;
        }
    }

    private final CollisionMap collision;
    private final List<Group> groups;
    private final Map<String, Group> byId;
    private final Map<TilePosition, Group> byTile;

    public DynamicObstacles(CollisionMap collision, List<Group> groups) {
        this.collision = Objects.requireNonNull(collision);
        this.groups = List.copyOf(groups);
        if (this.groups.size() > MAX_GROUPS) {
            throw new IllegalArgumentException("Too many obstacle groups");
        }
        var ids = new HashMap<String, Group>();
        var cells = new HashMap<TilePosition, Group>();
        var flags = new HashSet<String>();
        for (var group : this.groups) {
            if (ids.putIfAbsent(group.id(), group) != null || !flags.add(group.flag())) {
                throw new IllegalArgumentException("Duplicate obstacle or flag: " + group.id());
            }
            for (var tile : group.tiles()) {
                if (!collision.isWalkable(tile) || cells.putIfAbsent(tile, group) != null) {
                    throw new IllegalArgumentException("Invalid or overlapping obstacle tile: " + group.id() + "/" + tile);
                }
            }
        }
        byId = Map.copyOf(ids);
        byTile = Map.copyOf(cells);
    }

    public CollisionMap collision() {
        return collision;
    }

    public List<Group> groups() {
        return groups;
    }

    public Group group(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Blank obstacle identifier");
        }
        var group = byId.get(id);
        if (group == null) {
            throw new IllegalArgumentException("Unknown obstacle: " + id);
        }
        return group;
    }

    /** Does not include static collision or dynamic entity occupancy. */
    public boolean isBlocked(TilePosition tile, Predicate<String> flags) {
        var group = byTile.get(tile);
        return group != null && group.blocked(flags);
    }
}
