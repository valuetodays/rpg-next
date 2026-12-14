package com.valuetodays.rpgnext.core.event;

import java.util.Map;

/** Validates cross-map references and destination spawn geometry before runtime use. */
public record EventCatalog(Map<String, EventMap> maps) {
    public EventCatalog {
        maps = Map.copyOf(maps);
        if (maps.isEmpty()) {
            throw new IllegalArgumentException("No maps");
        }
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
                    }
                }
            }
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
