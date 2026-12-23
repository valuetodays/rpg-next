package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventMap.PLAYER_ID;

/** Stable identity bindings for local scene slots, independent of graphics and display names. */
public record SceneActorIdentities(Map<String, String> bindings) {
    public SceneActorIdentities {
        bindings = Map.copyOf(bindings);
        for (var entry : bindings.entrySet()) {
            if (entry.getKey().isBlank() || !entry.getValue().matches("char_[a-z]+")) {
                throw new IllegalArgumentException("Invalid scene identity: " + entry);
            }
        }
    }

    public static SceneActorIdentities empty() {
        return new SceneActorIdentities(Map.of());
    }

    /** One non-control slot per permanent identity on each map; reuse across maps is allowed. */
    public void validateCatalog(EventCatalog catalog) {
        var worldIds = catalog.worldNpcHomes().keySet();
        if (bindings.values().stream().anyMatch(worldIds::contains)) {
            throw new IllegalArgumentException("World NPC identities cannot also bind playable scene slots");
        }
        var known = new HashSet<String>();
        known.add(PLAYER_ID);
        for (var map : catalog.maps().values()) {
            if (map.worldNpcs().keySet().stream().anyMatch(bindings::containsKey)) {
                throw new IllegalArgumentException("World NPC slot cannot also bind a playable scene actor");
            }
            var identities = new HashSet<String>();
            for (String actor : map.npcSpawns().keySet()) {
                known.add(actor);
                String identity = bindings.get(actor);
                if (identity != null && !identities.add(identity)) {
                    throw new IllegalArgumentException("Duplicate scene identity on " + map.id() + ": " + identity);
                }
            }
        }
        if (!known.containsAll(bindings.keySet())) {
            throw new IllegalArgumentException("Unknown local actor identity binding");
        }
    }

    public boolean representsLeader(String actor, String leader) {
        return !PLAYER_ID.equals(actor) && leader != null && leader.equals(bindings.get(actor));
    }

    public boolean conflicts(String leader, Set<String> liveActors) {
        return liveActors.stream().anyMatch(actor -> representsLeader(actor, leader));
    }

    /** Filter occupancy itself, never just the rendering, for flag-driven ordinary actors. */
    public Map<String, TilePosition> activeNpcSpawns(EventMap map, Map<String, Boolean> flags, String leader) {
        var active = new HashMap<>(map.activeNpcSpawns(flags));
        active.keySet().removeIf(actor -> representsLeader(actor, leader));
        return Map.copyOf(active);
    }
}
