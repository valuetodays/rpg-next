package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Explicit task and discovery hints built exclusively on the shared E interaction projection. */
public final class TaskInteractionMarkers {
    private TaskInteractionMarkers() {}

    /** One stable eligible anchor per event. Ready refers to a real faced target, which can be another tile. */
    public record Marker(String eventId, TaskHint kind, TilePosition anchor, boolean actorAnchor,
                         TilePosition readyTile) {}

    public static List<Marker> collect(RuntimeCoordinator runtime, EventMatcher.Resources resources) {
        if (runtime == null) {
            return List.of();
        }
        var definitions = runtime.map().events().stream().collect(Collectors.toMap(EventDefinition::id, Function.identity()));
        var positions = runtime.movement().positions();
        return InteractionTargets.collect(runtime, resources, event -> event.taskHint() != TaskHint.NONE)
            .stream().map(target -> {
                var event = definitions.get(target.eventId());
                // Geometry remains stable across player facing; choose only a currently eligible tile.
                var origin = target.labelTile();
                var anchor = target.tiles().stream().min(Comparator
                    .comparingLong((TilePosition tile) -> Math.abs((long) tile.x() - origin.x()) + Math.abs((long) tile.y() - origin.y()))
                    .thenComparingInt(TilePosition::x).thenComparingInt(TilePosition::y)).orElseThrow();
                boolean actor = event.triggers().stream().anyMatch(trigger ->
                    trigger instanceof ActorInteraction npc && anchor.equals(positions.get(npc.actorId())));
                return new Marker(event.id(), event.taskHint(), anchor, actor, target.readyTile());
            }).toList();
    }
}
