package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import com.valuetodays.rpgnext.core.event.EventMap;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

/** Static geometry audit; narrative flag sequencing is tested by the actual full routes. */
class ContentReachabilityTest {
    private static Set<TilePosition> neighbors(TilePosition tile) {
        return Set.of(new TilePosition(tile.x() + 1, tile.y()), new TilePosition(tile.x() - 1, tile.y()),
            new TilePosition(tile.x(), tile.y() + 1), new TilePosition(tile.x(), tile.y() - 1));
    }

    private static Set<TilePosition> reachable(EventMap map, TilePosition spawn) {
        var found = new HashSet<TilePosition>();
        var queue = new ArrayDeque<TilePosition>();
        found.add(spawn);
        queue.add(spawn);
        while (!queue.isEmpty()) {
            for (var next : neighbors(queue.removeFirst())) {
                if (map.collision().isWalkable(next) && !map.npcSpawns().containsValue(next) && found.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return found;
    }

    @Test void allMapsAndEventApproachesAreGeometricallyReachable() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var pack = ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            var reachedMaps = new HashSet<String>();
            var queue = new ArrayDeque<String>();
            queue.add(pack.initialMap());
            reachedMaps.add(pack.initialMap());
            while (!queue.isEmpty()) {
                var map = pack.catalog().map(queue.removeFirst());
                for (var event : map.events()) {
                    for (var action : event.actions()) {
                        if (action instanceof TransferMap transfer && reachedMaps.add(transfer.mapId())) {
                            queue.add(transfer.mapId());
                        }
                    }
                }
            }
            assertEquals(pack.catalog().maps().keySet(), reachedMaps);
            for (var map : pack.catalog().maps().values()) {
                var reachable = reachable(map, map.defaultSpawn());
                for (var event : map.events()) {
                    for (var trigger : event.triggers()) {
                        boolean accessible = switch (trigger) {
                            case ActorInteraction actor -> neighbors(map.npcSpawns().get(actor.actorId()))
                                .stream().anyMatch(reachable::contains);
                            case RegionInteraction region -> map.regions().get(region.regionId()).tiles().stream()
                                .flatMap(tile -> neighbors(tile).stream()).anyMatch(reachable::contains);
                            case SceneContinuation ignored -> true; // Cross-map references validated by EventCatalog.
                            case PositionTrigger position -> map.regions().get(position.regionId()).tiles().stream()
                                .anyMatch(reachable::contains);
                        };
                        assertTrue(accessible, map.id() + "/" + event.id() + " has no reachable approach");
                    }
                    for (var action : event.actions()) {
                        if (action instanceof TransferMap transfer) {
                            var destination = pack.catalog().map(transfer.mapId());
                            assertTrue(reachable(destination, destination.defaultSpawn()).contains(transfer.spawn()),
                                "Transfer arrival isolated: " + map.id() + "/" + event.id());
                        }
                    }
                }
            }
        }
    }
}
