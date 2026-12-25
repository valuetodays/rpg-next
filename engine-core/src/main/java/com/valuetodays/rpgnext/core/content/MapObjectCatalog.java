package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Authored map-local presentation objects. Events remain the sole interaction and persistence authority. */
public record MapObjectCatalog(List<Definition> definitions) {
    /** Static map collision remains authoritative; objects contribute no dynamic blockage. */
    public enum Collision { MAP }
    public enum Kind { OBJECT, CHEST }

    /** Null imageId uses the temporary generic placeholder. Null eventId denotes decoration. */
    public record Definition(String mapId, String id, TilePosition tile, String imageId,
                             String eventId, List<FlagCondition> conditions, Collision collision,
                             Kind kind, String openedImageId) {
        public Definition(String mapId, String id, TilePosition tile, String imageId,
                          String eventId, List<FlagCondition> conditions, Collision collision) {
            this(mapId, id, tile, imageId, eventId, conditions, collision, Kind.OBJECT, null);
        }

        public Definition {
            requireId(mapId);
            requireId(id);
            Objects.requireNonNull(tile);
            Objects.requireNonNull(collision);
            Objects.requireNonNull(kind);
            if (kind == Kind.CHEST && eventId == null) {
                throw new IllegalArgumentException("Chest requires a linked LOOT event: " + id);
            }
            if (openedImageId != null) {
                requireId(openedImageId);
                if (kind != Kind.CHEST) {
                    throw new IllegalArgumentException("Opened image requires a chest: " + id);
                }
            }
            conditions = List.copyOf(conditions);
            if (imageId != null) {
                requireId(imageId);
            }
            if (eventId != null) {
                requireId(eventId);
                if (!conditions.isEmpty()) {
                    throw new IllegalArgumentException("Linked map object must use event guards: " + id);
                }
            }
            if (conditions.stream().map(FlagCondition::flagId).distinct().count() != conditions.size()) {
                throw new IllegalArgumentException("Duplicate map object flag guard: " + id);
            }
        }

        public String imageFor(boolean opened) {
            return opened && kind == Kind.CHEST ? openedImageId : imageId;
        }
    }

    public MapObjectCatalog {
        definitions = List.copyOf(definitions);
        var ids = new HashSet<List<String>>();
        var anchors = new HashSet<List<Object>>();
        for (var object : definitions) {
            if (!ids.add(List.of(object.mapId(), object.id()))
                || !anchors.add(List.of(object.mapId(), object.tile()))) {
                throw new IllegalArgumentException("Duplicate map object ID or tile: " + object.mapId() + "/" + object.id());
            }
        }
    }

    public static MapObjectCatalog empty() {
        return new MapObjectCatalog(List.of());
    }

    public void validateCatalog(EventCatalog catalog) {
        Set<String> declaredFlags = new HashSet<>();
        catalog.maps().values().forEach(map -> map.events().forEach(event ->
            event.actions().forEach(action -> declaredFlags.addAll(EventDefinition.writtenFlags(action)))));
        for (var object : definitions) {
            var map = catalog.map(object.mapId());
            var tile = object.tile();
            if (!map.collision().grid().contains(tile.x(), tile.y())) {
                throw new IllegalArgumentException("Map object outside map: " + object.id());
            }
            for (var condition : object.conditions()) {
                if (!declaredFlags.contains(condition.flagId())) {
                    throw new IllegalArgumentException("Unknown map object presence flag: " + condition.flagId());
                }
            }
            if (object.eventId() == null) {
                continue;
            }
            var event = linkedEvent(map, object.eventId());
            if (!event.eligibility().allows(true) || event.repeat() != Repeat.ONCE
                || event.triggers().size() != 1 || !(event.triggers().getFirst() instanceof RegionInteraction region)
                || !map.regions().get(region.regionId()).tiles().equals(Set.of(tile))) {
                throw new IllegalArgumentException("Linked map object requires a matching single-tile ONCE player REGION: " + object.id());
            }
            if (object.kind() == Kind.CHEST && (event.actions().size() != 1
                || !(event.actions().getFirst() instanceof GrantLoot))) {
                throw new IllegalArgumentException("Chest must link a single LOOT action: " + object.id());
            }
            if (List.of(new TilePosition(tile.x() - 1, tile.y()), new TilePosition(tile.x() + 1, tile.y()),
                new TilePosition(tile.x(), tile.y() - 1), new TilePosition(tile.x(), tile.y() + 1))
                .stream().noneMatch(map.collision()::isWalkable)) {
                throw new IllegalArgumentException("Linked map object has no walkable neighbour: " + object.id());
            }
        }
    }

    /** Read-only visibility, not an E-ready query. A dialogue or transient occupant cannot consume an object. */
    public List<Definition> visible(RuntimeCoordinator runtime, EventMatcher.Resources resources) {
        if (runtime == null) {
            return List.of();
        }
        var map = runtime.map();
        var progress = runtime.progress();
        var flags = progress.flags();
        var completed = progress.completedOnce();
        var active = runtime.activeEvent();
        return definitions.stream().filter(object -> object.mapId().equals(map.id())).filter(object -> {
            if (object.eventId() == null) {
                return object.conditions().stream().allMatch(condition ->
                    flags.getOrDefault(condition.flagId(), false) == condition.expected());
            }
            if (completed.contains(new EventKey(map.id(), object.eventId()))) {
                return object.kind() == Kind.CHEST;
            }
            // Keep a started interaction's object visible through its dialogue/action sequence.
            if (active != null && object.eventId().equals(active.eventId())) {
                return true;
            }
            return EventMatcher.nonSpatialConditionsHold(linkedEvent(map, object.eventId()), flags, resources);
        }).toList();
    }

    /** The existing successful ONCE key is the only persistent opened-state authority. */
    public static boolean isOpened(RuntimeCoordinator runtime, Definition object) {
        return runtime != null && object.kind() == Kind.CHEST && runtime.map().id().equals(object.mapId())
            && runtime.progress().completedOnce().contains(new EventKey(object.mapId(), object.eventId()));
    }

    private static EventDefinition linkedEvent(EventMap map, String eventId) {
        return map.events().stream().filter(event -> event.id().equals(eventId)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown map object event: " + map.id() + "/" + eventId));
    }

    private static void requireId(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid map object identifier: " + id);
        }
    }
}
