package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.GridMovement;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.SceneActorIdentities;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Opt-in recognition of an old static local NPC anchor; never a general actor-set repair. */
public record StaticNpcRelocations(List<Rule> rules) {
    public record Rule(String fromMap, String actor, TilePosition fromTile, String toMap,
                       Set<TilePosition> formerBlocked) {
        public Rule {
            Objects.requireNonNull(fromMap);
            Objects.requireNonNull(actor);
            Objects.requireNonNull(fromTile);
            Objects.requireNonNull(toMap);
            formerBlocked = Set.copyOf(formerBlocked);
            if (fromMap.equals(toMap) || EventMap.PLAYER_ID.equals(actor) || formerBlocked.contains(fromTile)) {
                throw new IllegalArgumentException("Invalid static NPC relocation");
            }
        }
    }

    public StaticNpcRelocations {
        rules = List.copyOf(rules);
        var sources = new java.util.HashSet<String>();
        var actors = new java.util.HashSet<String>();
        for (var rule : rules) {
            if (!sources.add(rule.fromMap()) || !actors.add(rule.actor())) {
                throw new IllegalArgumentException("Only one static relocation per source map and actor");
            }
        }
    }

    public static StaticNpcRelocations empty() {
        return new StaticNpcRelocations(List.of());
    }

    public void validateCatalog(EventCatalog catalog, SceneActorIdentities identities) {
        for (var rule : rules) {
            var from = catalog.map(rule.fromMap());
            var to = catalog.map(rule.toMap());
            String actor = rule.actor();
            if (from.npcSpawns().containsKey(actor) || !to.npcSpawns().containsKey(actor)
                || to.npcPresence().containsKey(actor) || to.sceneOnly().contains(actor)
                || to.npcRoutines().containsKey(actor) || to.worldNpcs().containsKey(actor)
                || identities.bindings().containsKey(actor) || catalog.worldNpcHomes().containsKey(actor)
                || catalog.maps().values().stream().anyMatch(map ->
                    !map.id().equals(to.id()) && map.npcSpawns().containsKey(actor))
                || !from.collision().isWalkable(rule.fromTile())
                || from.npcSpawns().containsValue(rule.fromTile())
                || from.obstacleGroups().stream().anyMatch(group -> group.tiles().contains(rule.fromTile())
                    || group.tiles().stream().anyMatch(rule.formerBlocked()::contains))
                || rule.formerBlocked().stream().anyMatch(tile -> !from.collision().isWalkable(tile))) {
                throw new IllegalArgumentException("Invalid static NPC relocation target: " + actor);
            }
        }
    }

    /** Only the exact obsolete local position/facing is removed; caller must still fully restore/validate. */
    public RuntimeCoordinator.Snapshot normalize(EventCatalog catalog, RuntimeCoordinator.Snapshot saved) {
        for (var rule : rules) {
            if (!rule.fromMap().equals(saved.mapId()) || !saved.positions().containsKey(rule.actor())) {
                continue;
            }
            String actor = rule.actor();
            if (!saved.positions().keySet().equals(saved.facing().keySet())
                || !rule.fromTile().equals(saved.positions().get(actor))
                || saved.localRoutines().containsKey(actor) || saved.worldNpcs().containsKey(actor)
                || saved.positions().values().stream().anyMatch(rule.formerBlocked()::contains)) {
                throw new IllegalArgumentException("Saved static NPC relocation shape differs: " + actor);
            }
            // Check the entire incoming occupancy before removing anything, including the obsolete actor.
            new GridMovement(catalog.map(saved.mapId()).dynamicObstacles(), saved.positions(),
                id -> saved.flags().getOrDefault(id, false));
            var positions = new HashMap<>(saved.positions());
            var facing = new HashMap<>(saved.facing());
            positions.remove(actor);
            facing.remove(actor);
            return new RuntimeCoordinator.Snapshot(saved.mapId(), positions, facing, saved.flags(),
                saved.completedOnce(), saved.completedPerLoad(), saved.worldNpcs(), saved.localRoutines(), saved.variables());
        }
        return saved;
    }
}
