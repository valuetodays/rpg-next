package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Blocking for settled ALL-lock scenes. No direct position writes. */
final class SceneBlocking {
    private SceneBlocking() {}

    static void faceGroup(EventContext context, List<String> actors) {
        if (actors.isEmpty()) {
            return;
        }
        var positions = context.positions();
        for (String actor : actors) {
            if (!positions.containsKey(actor) || !context.idle(actor)) {
                throw new IllegalStateException("Unavailable dialogue actor: " + actor);
            }
        }
        for (int i = 0; i < actors.size(); i++) {
            String actor = actors.get(i);
            var from = positions.get(actor);
            var to = positions.get(actors.get(i == 0 ? 1 : 0));
            int dx = to.x() - from.x();
            int dy = to.y() - from.y();
            Direction direction = Math.abs(dx) >= Math.abs(dy)
                ? (dx > 0 ? Direction.RIGHT : Direction.LEFT)
                : (dy > 0 ? Direction.UP : Direction.DOWN);
            context.faceActor(new FaceActor(actor, direction));
        }
    }

    private record Step(TilePosition from, Direction direction, int distance) {}

    static ArrayDeque<MoveActor> plan(EventMap map, Map<String, TilePosition> positions, WalkTo walk) {
        return plan(map, positions, walk, Set.of());
    }

    static ArrayDeque<MoveActor> plan(EventMap map, Map<String, TilePosition> positions, WalkTo walk,
                                      Set<TilePosition> keepClear) {
        return plan(map, positions, walk, keepClear, tile -> true);
    }

    static ArrayDeque<MoveActor> plan(EventMap map, Map<String, TilePosition> positions, WalkTo walk,
                                      Set<TilePosition> keepClear, Predicate<TilePosition> terrainAllows) {
        var start = positions.get(walk.actorId());
        if (start == null) {
            throw new IllegalStateException("Missing walking actor: " + walk.actorId());
        }
        var occupied = new HashSet<>(positions.values());
        occupied.addAll(keepClear);
        var queue = new ArrayDeque<TilePosition>();
        var previous = new HashMap<TilePosition, Step>();
        queue.add(start);
        previous.put(start, new Step(null, null, 0));
        while (!queue.isEmpty()) {
            var tile = queue.removeFirst();
            if (walk.targets().contains(tile)) {
                var route = new ArrayDeque<MoveActor>();
                while (!tile.equals(start)) {
                    var step = previous.get(tile);
                    route.addFirst(new MoveActor(walk.actorId(), step.direction(), 1, walk.speed()));
                    tile = step.from();
                }
                return route;
            }
            int distance = previous.get(tile).distance() + 1;
            if (distance > 64) {
                continue;
            }
            for (var direction : Direction.values()) {
                var next = switch (direction) {
                    case LEFT -> new TilePosition(tile.x() - 1, tile.y());
                    case RIGHT -> new TilePosition(tile.x() + 1, tile.y());
                    case UP -> new TilePosition(tile.x(), tile.y() + 1);
                    case DOWN -> new TilePosition(tile.x(), tile.y() - 1);
                };
                if (!previous.containsKey(next) && !occupied.contains(next)
                    && map.collision().grid().contains(next.x(), next.y()) && map.collision().isWalkable(next)
                    && terrainAllows.test(next)) {
                    previous.put(next, new Step(tile, direction, distance));
                    queue.addLast(next);
                }
            }
        }
        throw new IllegalStateException("No free scene destination within 64 steps: " + walk.actorId());
    }
}
