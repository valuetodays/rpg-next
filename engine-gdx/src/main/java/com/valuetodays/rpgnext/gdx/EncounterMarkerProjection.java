package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventMap;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** One visual encounter cue per region, independent of the logical entry tiles. */
final class EncounterMarkerProjection {
    private EncounterMarkerProjection() {}

    record Marker(String id, String name, TilePosition anchor) {}

    static List<Marker> collect(GameSession session, StoryArtPlan art) {
        var runtime = session.runtime();
        if (runtime == null) {
            return List.of();
        }
        var encounters = session.markers();
        if (encounters.isEmpty()) {
            return List.of();
        }
        // Existing authored hostile actors are already visible through the ordinary actor pass.
        // Their current committed tiles and declared art roles are presentation data, not event guards.
        var hostileTiles = runtime.movement().positions().entrySet().stream()
            .filter(entry -> !EventMap.PLAYER_ID.equals(entry.getKey()))
            .filter(entry -> hostile(art.role(entry.getKey())))
            .map(java.util.Map.Entry::getValue).collect(Collectors.toUnmodifiableSet());
        return encounters.stream()
            .flatMap(marker -> project(marker, hostileTiles, runtime.map().collision()::isWalkable).stream())
            .distinct().toList();
    }

    private static boolean hostile(StoryArtPlan.Role role) {
        return role == StoryArtPlan.Role.ENEMY || role == StoryArtPlan.Role.BOSS;
    }

    static Optional<Marker> project(GameSession.Marker encounter, Set<TilePosition> hostileTiles,
                                    Predicate<TilePosition> walkable) {
        var tiles = encounter.tiles();
        if (tiles.isEmpty() || tiles.stream().anyMatch(hostileTiles::contains)) {
            return Optional.empty();
        }
        // Static authored bounds: no per-frame shifting with player movement or NPC occupancy.
        long centerX2 = (long) tiles.stream().mapToInt(TilePosition::x).min().orElseThrow()
            + tiles.stream().mapToInt(TilePosition::x).max().orElseThrow();
        long centerY2 = (long) tiles.stream().mapToInt(TilePosition::y).min().orElseThrow()
            + tiles.stream().mapToInt(TilePosition::y).max().orElseThrow();
        return tiles.stream().filter(walkable)
            .min(Comparator.comparingLong((TilePosition tile) ->
                Math.abs(2L * tile.x() - centerX2) + Math.abs(2L * tile.y() - centerY2))
                .thenComparingInt(TilePosition::x).thenComparingInt(TilePosition::y))
            .map(anchor -> new Marker(encounter.id(), encounter.name(), anchor));
    }
}
