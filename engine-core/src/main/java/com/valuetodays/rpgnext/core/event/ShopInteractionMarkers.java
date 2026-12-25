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
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Read-only projection of discoverable shop interactions; never admits or executes an event. */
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
        var completed = runtime.progress().completedOnce();
        var perLoad = runtime.completedPerLoad();
        var positions = movement.positions();
        var result = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (!(event.actions().getFirst() instanceof OpenShop) || !repeatable(map, event, completed, perLoad)
                || !EventMatcher.nonSpatialConditionsHold(event, flags, resources)) {
                continue;
            }
            Set<TilePosition> targets = switch (event.triggers().getFirst()) {
                case RegionInteraction region -> map.regions().get(region.regionId()).tiles();
                case ActorInteraction actor -> positions.containsKey(actor.actorId())
                    ? Set.of(positions.get(actor.actorId())) : Set.of();
                default -> Set.of();
            };
            var tiles = new LinkedHashSet<TilePosition>();
            TilePosition ready = null;
            for (var target : targets) {
                String actor = movement.occupantAt(target);
                if (EventMap.PLAYER_ID.equals(actor)) {
                    actor = null;
                }
                if (actor != null && movement.state(actor) != MovementState.IDLE) {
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
                    if (!isShopTarget(map, event, fact, projected, flags, resources, completed, perLoad)) {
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

    private static boolean isShopTarget(EventMap map, EventDefinition shop, TriggerFact.Interaction fact,
                                        Map<String, TilePosition> positions, Map<String, Boolean> flags,
                                        EventMatcher.Resources resources, Set<GameProgress.EventKey> completed,
                                        Set<String> perLoad) {
        var candidates = EventMatcher.candidates(map, fact);
        // NPC dispatch selects a single actor branch even when a region also matches.
        if (fact.targetActorId() != null) {
            var actors = candidates.stream().filter(event -> event.triggers().stream().anyMatch(trigger ->
                trigger instanceof ActorInteraction actor && actor.actorId().equals(fact.targetActorId()))).toList();
            if (!actors.isEmpty()) {
                return actors.stream().filter(event -> repeatable(map, event, completed, perLoad)
                    && EventMatcher.conditionsHold(map, event, fact.actorId(), positions, flags, resources))
                    .findFirst().map(shop::equals).orElse(false);
            }
        }
        // Region dispatch queues all candidates. Only advertise a sole currently eligible shop,
        // not an ambiguous tile that can lead to another dialogue before/after trading.
        var eligible = candidates.stream().filter(event -> repeatable(map, event, completed, perLoad)
            && EventMatcher.conditionsHold(map, event, fact.actorId(), positions, flags, resources)).toList();
        return eligible.size() == 1 && eligible.getFirst().equals(shop);
    }

    private static boolean repeatable(EventMap map, EventDefinition event,
                                      Set<GameProgress.EventKey> completed, Set<String> perLoad) {
        return switch (event.repeat()) {
            case REPEATABLE -> true;
            case ONCE_PER_MAP_LOAD -> !perLoad.contains(event.id());
            case ONCE -> !completed.contains(new GameProgress.EventKey(map.id(), event.id()));
        };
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
