package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementState;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Read-only local interaction discovery; never admits or executes an event. */
public final class InteractionTargets {
    private InteractionTargets() {}

    /** Label is a geometric anchor, not a claim that this tile is currently eligible. */
    public record Marker(String eventId, Set<TilePosition> tiles, TilePosition readyTile, TilePosition labelTile) {
        public Marker {
            tiles = Set.copyOf(tiles);
            Objects.requireNonNull(labelTile);
        }
    }

    public static List<Marker> collect(RuntimeCoordinator runtime, EventMatcher.Resources resources,
                                       Predicate<EventDefinition> included) {
        Objects.requireNonNull(included);
        if (runtime == null || runtime.activeEvent() != null || !runtime.pendingEvents().isEmpty()
            || runtime.locked(EventMap.PLAYER_ID)) {
            return List.of();
        }
        var map = runtime.map();
        var movement = runtime.movement();
        var player = movement.position(EventMap.PLAYER_ID);
        boolean idle = movement.state(EventMap.PLAYER_ID) == MovementState.IDLE;
        var facingTarget = front(player, runtime.facing(EventMap.PLAYER_ID));
        var flags = runtime.progress().flags();
        var progress = runtime.progress();
        var perLoad = runtime.completedPerLoad();
        var positions = movement.positions();
        var result = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (!included.test(event) || !EventMatcher.repeatable(map, event, progress, perLoad)
                || !event.eligibility().allows(true) || !EventMatcher.nonSpatialConditionsHold(event, flags, resources)) {
                continue;
            }
            var targets = new LinkedHashSet<TilePosition>();
            for (var trigger : event.triggers()) {
                switch (trigger) {
                    case RegionInteraction region -> targets.addAll(map.regions().get(region.regionId()).tiles());
                    case ActorInteraction actor -> {
                        if (positions.containsKey(actor.actorId())) {
                            targets.add(positions.get(actor.actorId()));
                        }
                    }
                    default -> { } // Position entry and scene continuations are not E interactions.
                }
            }
            var tiles = new LinkedHashSet<TilePosition>();
            TilePosition ready = null;
            for (var target : targets) {
                String actor = movement.occupantAt(target);
                if (EventMap.PLAYER_ID.equals(actor)) {
                    actor = null;
                }
                String incoming = movement.reservedBy(target);
                // Routine arrival can become the actor selected at E admission. Do not advertise
                // a moving or reserved NPC target until it has settled.
                if (actor != null && movement.state(actor) != MovementState.IDLE
                    || incoming != null && !EventMap.PLAYER_ID.equals(incoming)) {
                    continue;
                }
                for (var direction : Direction.values()) {
                    var origin = front(target, direction);
                    String occupant = movement.occupantAt(origin);
                    String reserved = movement.reservedBy(origin);
                    if (!map.collision().isWalkable(origin)
                        || (occupant != null && !EventMap.PLAYER_ID.equals(occupant))
                        || (reserved != null && !EventMap.PLAYER_ID.equals(reserved))) {
                        continue;
                    }
                    var projected = new HashMap<>(positions);
                    projected.put(EventMap.PLAYER_ID, origin);
                    var fact = new TriggerFact.Interaction(runtime.mapLoadId(), EventMap.PLAYER_ID, origin, target, actor);
                    var eligible = EventMatcher.previewInteraction(map, fact, projected, flags, resources,
                        candidate -> EventMatcher.repeatable(map, candidate, progress, perLoad));
                    // Ambiguous region queues can change state between events. Only advertise
                    // a target that has one currently eligible branch; do not predict future actions.
                    if (eligible.size() != 1 || !eligible.getFirst().equals(event)) {
                        continue;
                    }
                    tiles.add(target);
                    if (idle && player.equals(origin) && facingTarget.equals(target)) {
                        ready = target;
                    }
                }
            }
            if (!tiles.isEmpty()) {
                result.add(new Marker(event.id(), tiles, ready, fixedLabelTile(map, targets)));
            }
        }
        return List.copyOf(result);
    }

    // Use authored geometry and static collision only. Dynamic occupants, facing, event priority
    // and flags can change eligible tiles without moving the label.
    private static TilePosition fixedLabelTile(EventMap map, Set<TilePosition> targets) {
        var approachable = targets.stream().filter(target -> Arrays.stream(Direction.values())
            .anyMatch(direction -> map.collision().isWalkable(front(target, direction)))).toList();
        // At least one statically approachable target exists whenever eligible tiles are nonempty.
        long centerX2 = (long) approachable.stream().mapToInt(TilePosition::x).min().orElseThrow()
            + approachable.stream().mapToInt(TilePosition::x).max().orElseThrow();
        long centerY2 = (long) approachable.stream().mapToInt(TilePosition::y).min().orElseThrow()
            + approachable.stream().mapToInt(TilePosition::y).max().orElseThrow();
        return approachable.stream().min(Comparator.comparingLong((TilePosition tile) ->
            Math.abs(2L * tile.x() - centerX2) + Math.abs(2L * tile.y() - centerY2))
            .thenComparingInt(TilePosition::x).thenComparingInt(TilePosition::y)).orElseThrow();
    }

    private static TilePosition front(TilePosition tile, Direction direction) {
        return switch (direction) {
            case LEFT -> new TilePosition(tile.x() - 1, tile.y());
            case RIGHT -> new TilePosition(tile.x() + 1, tile.y());
            case UP -> new TilePosition(tile.x(), tile.y() + 1);
            case DOWN -> new TilePosition(tile.x(), tile.y() - 1);
        };
    }
}
