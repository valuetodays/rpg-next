package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import java.util.HashMap;
import java.util.Map;
import static com.valuetodays.rpgnext.gdx.ExplorationCamera.*;

/** Map-local static layers. Live actor occupancy is sampled separately every frame. */
final class GridInspector {
    enum Kind { SOLID, TOUCH, INTERACT, PORTAL, NPC, PLAYER }
    private EventMap source;
    private final Map<TilePosition, Kind> triggers = new HashMap<>();

    void select(EventMap map) {
        if (source == map) {
            return;
        }
        source = map;
        triggers.clear();
        for (var event : map.events()) {
            boolean transfer = event.actions().stream().anyMatch(EventDefinition.TransferMap.class::isInstance);
            for (var trigger : event.triggers()) {
                if (trigger instanceof EventDefinition.PositionTrigger touch) {
                    mark(touch.regionId(), transfer ? Kind.PORTAL : Kind.TOUCH);
                } else if (trigger instanceof EventDefinition.RegionInteraction use) {
                    mark(use.regionId(), transfer ? Kind.PORTAL : Kind.INTERACT);
                }
            }
        }
    }

    private void mark(String region, Kind kind) {
        for (var tile : source.regions().get(region).tiles()) {
            triggers.merge(tile, kind, (a, b) -> a.ordinal() > b.ordinal() ? a : b);
        }
    }

    Kind trigger(TilePosition tile) { return triggers.get(tile); }

    interface Paint {
        void fill(Kind kind, float x, float y, float width, float height);
    }

    void draw(float cx, float cy, Map<String, TilePosition> actors, Paint target) {
        var grid = source.collision().grid();
        int size = grid.tileSize();
        int endX = endVisibleTile(cx, VIEW_WIDTH, grid.columns(), size);
        int endY = endVisibleTile(cy, VIEW_HEIGHT, grid.rows(), size);
        int firstX = firstVisibleTile(cx, VIEW_WIDTH, grid.columns(), size);
        int firstY = firstVisibleTile(cy, VIEW_HEIGHT, grid.rows(), size);
        float left = VIEW_LEFT + VIEW_WIDTH / 2 - cx;
        float bottom = VIEW_BOTTOM + VIEW_HEIGHT / 2 - cy;
        for (int y = firstY; y < endY; y++) {
            for (int x = firstX; x < endX; x++) {
                var tile = new TilePosition(x, y);
                if (!source.collision().isWalkable(tile)) {
                    paint(target, Kind.SOLID, left, bottom, size, tile, 1);
                }
                var region = triggers.get(tile);
                if (region != null) {
                    paint(target, region, left, bottom, size, tile, 3);
                }
            }
        }
        actors.forEach((id, tile) -> paint(target, id.equals("player") ? Kind.PLAYER : Kind.NPC,
            left, bottom, size, tile, size * .29f));
    }

    private static void paint(Paint target, Kind kind, float left, float bottom, int size,
                              TilePosition tile, float inset) {
        float x = left + tile.x() * size;
        float y = bottom + tile.y() * size;
        float x1 = Math.max(VIEW_LEFT, x + inset);
        float y1 = Math.max(VIEW_BOTTOM, y + inset);
        float x2 = Math.min(VIEW_LEFT + VIEW_WIDTH, x + size - inset);
        float y2 = Math.min(VIEW_BOTTOM + VIEW_HEIGHT, y + size - inset);
        if (x2 > x1 && y2 > y1) {
            target.fill(kind, x1, y1, x2 - x1, y2 - y1);
        }
    }
}
