package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.MapSpatialData;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Optimistic static approach from any authored spawn. Scripted movement and state are not simulated. */
final class StoryAccess {
    enum Result { CLEAR, SEPARATED, CROSSES_ENTER }
    record Risk(String event, String target, Result result) {
        String detail() {
            return target + (result == Result.SEPARATED
                ? " · 从所有出生点按四方向行走均无可用交互邻格"
                : " · 到达交互邻格需经过自动触发区，请核对触发时机");
        }
    }

    private final Set<TilePosition> floor;
    private final Set<TilePosition> quiet;

    StoryAccess(Set<TilePosition> starts, Predicate<TilePosition> walkable, Set<TilePosition> enters) {
        floor = flood(starts, walkable);
        quiet = flood(starts, tile -> walkable.test(tile) && !enters.contains(tile));
    }

    private static List<TilePosition> neighbors(TilePosition p) {
        return List.of(new TilePosition(p.x() - 1, p.y()), new TilePosition(p.x() + 1, p.y()),
            new TilePosition(p.x(), p.y() - 1), new TilePosition(p.x(), p.y() + 1));
    }

    private static Set<TilePosition> flood(Set<TilePosition> starts, Predicate<TilePosition> walkable) {
        var queue = new ArrayDeque<TilePosition>();
        var visited = new HashSet<TilePosition>();
        for (var tile : starts) {
            if (walkable.test(tile) && visited.add(tile)) {
                queue.addLast(tile);
            }
        }
        while (!queue.isEmpty()) {
            for (var next : neighbors(queue.removeFirst())) {
                if (walkable.test(next) && visited.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return visited;
    }

    List<TilePosition> quietSides(TilePosition target) {
        return neighbors(target).stream().filter(quiet::contains).toList();
    }

    Result approach(Set<TilePosition> targets) {
        boolean adjacent = false;
        for (var tile : targets) {
            for (var side : neighbors(tile)) {
                if (quiet.contains(side)) {
                    return Result.CLEAR;
                }
                adjacent |= floor.contains(side);
            }
        }
        return adjacent ? Result.CROSSES_ENTER : Result.SEPARATED;
    }

    private static StoryAccess forMap(StoryContentBundle bundle, MapSpatialData map) {
        var enters = new HashSet<TilePosition>();
        for (var event : bundle.chapter().catalog().map(map.id()).events()) {
            for (var trigger : event.triggers()) {
                if (trigger instanceof PositionTrigger p && p.transition() == Transition.ENTER) {
                    enters.addAll(map.regions().get(p.regionId()).tiles());
                }
            }
        }
        return new StoryAccess(Set.copyOf(map.spawnPoints().values()), map.collision()::isWalkable, enters);
    }

    static List<Risk> check(StoryContentBundle bundle, StoryIndex index) {
        var maps = new HashMap<String, StoryAccess>();
        var risks = new ArrayList<Risk>();
        for (var node : index.nodes().values()) {
            var map = bundle.maps().spatialCatalog().map(node.map());
            var access = maps.computeIfAbsent(node.map(), ignored -> forMap(bundle, map));
            for (var trigger : node.event().triggers()) {
                Set<TilePosition> tiles;
                String label;
                if (trigger instanceof ActorInteraction a) {
                    var anchor = map.actorAnchors().get(a.actorId());
                    if (anchor == null) {
                        continue;
                    }
                    tiles = Set.of(anchor);
                    label = "ACTOR " + a.actorId() + " (" + anchor.x() + "," + anchor.y() + ")";
                } else if (trigger instanceof RegionInteraction r) {
                    tiles = map.regions().get(r.regionId()).tiles();
                    label = "REGION " + r.regionId();
                } else {
                    continue;
                }
                var result = access.approach(tiles);
                if (result != Result.CLEAR) {
                    risks.add(new Risk(node.key(), label, result));
                }
            }
        }
        return List.copyOf(risks);
    }
}
