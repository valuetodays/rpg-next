package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.MapSpatialCatalog;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.event.EventDefinition.PositionTrigger;
import com.valuetodays.rpgnext.core.event.EventDefinition.SetFlag;
import com.valuetodays.rpgnext.core.event.EventDefinition.CommitFlags;
import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.TransferMap;
import com.valuetodays.rpgnext.core.event.EventDefinition.Transition;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Floor markers derived from the same event definitions that execute transitions. */
final class ChapterPortals {
    static final String ENDING_LABEL = "章节出口";
    static final String ENDING_MESSAGE = "敬请期待第二章";
    private static final float DEGREES_PER_SECOND = 45f;

    record Marker(String regionId, TilePosition tile, String label, boolean ending) {}

    private ChapterPortals() {}

    static Map<String, List<Marker>> collect(ChapterOneMapContent chapter,
                                             MapSpatialCatalog spatial, String endingFlag) {
        var result = new HashMap<String, List<Marker>>();
        for (var map : chapter.catalog().maps().values()) {
            var markers = new TreeMap<String, Marker>();
            for (var event : map.events()) {
                // Scene transfers are explicit scripted continuations, not walkable floor portals.
                var transfer = event.actions().stream().filter(TransferMap.class::isInstance)
                    .map(TransferMap.class::cast).filter(action -> action.nextEvent() == null)
                    .findFirst().orElse(null);
                boolean ending = event.actions().stream().anyMatch(action ->
                    (action instanceof SetFlag flag && flag.flagId().equals(endingFlag) && flag.value())
                        || (action instanceof CommitFlags commit && Boolean.TRUE.equals(commit.updates().get(endingFlag)))
                        || (action instanceof MoneyChange money && money.transition() != null
                            && Boolean.TRUE.equals(money.transition().updates().get(endingFlag))));
                if (transfer == null && !ending) {
                    continue;
                }
                if (event.triggers().size() != 1
                    || !(event.triggers().getFirst() instanceof PositionTrigger trigger)
                    || trigger.transition() != Transition.ENTER) {
                    throw new IllegalArgumentException("Portal must use ENTER: " + map.id() + "/" + event.id());
                }
                var region = map.regions().get(trigger.regionId());
                if (region.tiles().size() != 1) {
                    throw new IllegalArgumentException("Portal must occupy one tile: " + map.id() + "/" + region.id());
                }
                var tile = region.tiles().iterator().next();
                if (!map.collision().isWalkable(tile) || map.npcSpawns().containsValue(tile)
                    || spatial.map(map.id()).spawnPoints().containsValue(tile)) {
                    throw new IllegalArgumentException("Portal overlaps collision, actor or spawn: " + map.id() + "/" + region.id());
                }
                String label = ending ? ENDING_LABEL : chapter.views().get(transfer.mapId()).name();
                var marker = new Marker(region.id(), tile, label, ending);
                var previous = markers.putIfAbsent(region.id(), marker);
                if (previous != null && !previous.equals(marker)) {
                    throw new IllegalArgumentException("Conflicting portal marker: " + map.id() + "/" + region.id());
                }
            }
            if (markers.values().stream().map(Marker::tile).distinct().count() != markers.size()) {
                throw new IllegalArgumentException("Overlapping portals: " + map.id());
            }
            result.put(map.id(), List.copyOf(markers.values()));
        }
        return Map.copyOf(result);
    }

    static float advanceAngle(float angle, float elapsedSeconds) {
        return (angle + DEGREES_PER_SECOND * elapsedSeconds) % 360f;
    }
}
