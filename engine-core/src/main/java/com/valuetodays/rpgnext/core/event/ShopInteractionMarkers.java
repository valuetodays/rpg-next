package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.OpenShop;

/** Shop-specific view of the common read-only interaction projection. */
public final class ShopInteractionMarkers {
    private ShopInteractionMarkers() {}

    /** Label is a geometric anchor, not a claim that this tile is currently eligible. */
    public record Marker(String eventId, Set<TilePosition> tiles, TilePosition readyTile, TilePosition labelTile) {
        public Marker {
            tiles = Set.copyOf(tiles);
            Objects.requireNonNull(labelTile);
        }
    }

    public static List<Marker> collect(RuntimeCoordinator runtime, EventMatcher.Resources resources) {
        return InteractionTargets.collect(runtime, resources, event -> event.actions().getFirst() instanceof OpenShop)
            .stream().map(marker -> new Marker(marker.eventId(), marker.tiles(), marker.readyTile(), marker.labelTile()))
            .toList();
    }
}
