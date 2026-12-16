package com.valuetodays.rpgnext.core.event;

import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;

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

    public EventMap map(String id) {
        var map = maps.get(id);
        if (map == null) {
            throw new IllegalArgumentException("Unknown map: " + id);
        }
        return map;
    }
}
