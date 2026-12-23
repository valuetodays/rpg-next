package com.valuetodays.rpgnext.core.event;

import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import com.valuetodays.rpgnext.core.TilePosition;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Validates cross-map references and destination spawn geometry before runtime use. */
public record EventCatalog(Map<String, EventMap> maps) {
    public EventCatalog {
        maps = Map.copyOf(maps);
        if (maps.isEmpty()) {
            throw new IllegalArgumentException("No maps");
        }
        var links = new HashMap<GameProgress.EventKey, GameProgress.EventKey>();
        for (var entry : maps.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Map key mismatch");
            }
            for (var event : entry.getValue().events()) {
                for (var action : event.actions()) {
                    if (action instanceof EventDefinition.TransferMap transfer) {
                        var destination = maps.get(transfer.mapId());
                        if (destination == null) {
                            throw new IllegalArgumentException("Unknown destination: " + transfer.mapId());
                        }
                        destination.initialPositions(transfer.spawn());
                        if (transfer.nextEvent() != null) {
                            var next = destination.events().stream()
                                .filter(candidate -> candidate.id().equals(transfer.nextEvent()))
                                .findFirst().orElseThrow(() -> new IllegalArgumentException(
                                    "Unknown scene continuation: " + transfer.mapId() + "/" + transfer.nextEvent()));
                            if (!(next.triggers().getFirst() instanceof EventDefinition.SceneContinuation)) {
                                throw new IllegalArgumentException("Target is not a scene continuation: " + next.id());
                            }
                            links.put(new GameProgress.EventKey(entry.getKey(), event.id()),
                                new GameProgress.EventKey(transfer.mapId(), next.id()));
                        }
                    }
                }
            }
        }
        for (var map : maps.values()) {
            for (var entry : map.npcRoutines().entrySet()) {
                var avoid = routineKeepClear(maps, map, entry.getKey());
                if (avoid.contains(map.npcSpawns().get(entry.getKey()))
                    || entry.getValue().steps().stream().anyMatch(step ->
                        step instanceof NpcRoutine.Move move && avoid.contains(move.target()))) {
                    throw new IllegalArgumentException("NPC routine anchor or waypoint overlaps protected tile: "
                        + map.id() + "/" + entry.getKey());
                }
            }
        }
        // Every segment has at most one terminal link. Reject cycles before starting the game.
        var checked = new HashSet<GameProgress.EventKey>();
        for (var start : links.keySet()) {
            var chain = new HashSet<GameProgress.EventKey>();
            var cursor = start;
            while (cursor != null && !checked.contains(cursor)) {
                if (!chain.add(cursor)) {
                    throw new IllegalArgumentException("Cyclic scene continuation: " + cursor);
                }
                cursor = links.get(cursor);
            }
            checked.addAll(chain);
        }
    }

    Set<TilePosition> routineKeepClear(EventMap map, String actor) {
        return routineKeepClear(maps, map, actor);
    }

    private static Set<TilePosition> routineKeepClear(Map<String, EventMap> maps, EventMap map, String actor) {
        var result = new HashSet<>(map.routineAvoid());
        // Reserve even currently absent actors' anchors, not just their live occupancy.
        map.npcSpawns().forEach((id, tile) -> {
            if (!id.equals(actor)) {
                result.add(tile);
            }
        });
        for (var source : maps.values()) {
            for (var event : source.events()) {
                for (var action : EventDefinition.expandedActions(event.actions())) {
                    if (action instanceof TransferMap transfer && transfer.mapId().equals(map.id())) {
                        result.add(transfer.spawn());
                    }
                    if (!source.id().equals(map.id())) {
                        continue;
                    }
                    if (action instanceof TransferMap) {
                        for (var trigger : event.triggers()) {
                            if (trigger instanceof PositionTrigger position) {
                                result.addAll(map.regions().get(position.regionId()).tiles());
                            } else if (trigger instanceof RegionInteraction interaction) {
                                result.addAll(map.regions().get(interaction.regionId()).tiles());
                            }
                        }
                    } else if (action instanceof SpawnActor spawn && !spawn.actorId().equals(actor)) {
                        result.add(spawn.tile());
                    } else if (action instanceof EnterCompanion entry && !entry.actorId().equals(actor)) {
                        result.addAll(entry.targets());
                    } else if (action instanceof WalkTo walk && !walk.actorId().equals(actor)) {
                        result.addAll(walk.targets());
                    }
                }
            }
        }
        return Set.copyOf(result);
    }

    public EventMap map(String id) {
        var map = maps.get(id);
        if (map == null) {
            throw new IllegalArgumentException("Unknown map: " + id);
        }
        return map;
    }
}
