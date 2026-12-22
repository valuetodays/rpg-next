package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Pure matching and read-only condition evaluation. Queue/repeat policy belongs to the scheduler. */
public final class EventMatcher {
    private EventMatcher() {}

    public static List<EventDefinition> candidates(EventMap map, TriggerFact fact) {
        if (!EventMap.PLAYER_ID.equals(fact.actorId()) && !map.npcSpawns().containsKey(fact.actorId())) {
            return List.of();
        }
        if (fact instanceof TriggerFact.Interaction i
            && !map.collision().grid().contains(i.target().x(), i.target().y())) {
            return List.of();
        }
        boolean player = EventMap.PLAYER_ID.equals(fact.actorId());
        return map.events().stream()
            .filter(event -> event.eligibility().allows(player))
            .filter(event -> event.triggers().stream().anyMatch(trigger -> matches(map, trigger, fact)))
            .sorted(Comparator.comparingInt(EventDefinition::priority).reversed()
                .thenComparing(EventDefinition::id))
            .toList();
    }

    private static boolean matches(EventMap map, Trigger trigger, TriggerFact fact) {
        return switch (trigger) {
            case PositionTrigger t -> {
                if (!(fact instanceof TriggerFact.Step step)) {
                    yield false;
                }
                var region = map.regions().get(t.regionId());
                boolean before = region.contains(step.from());
                boolean after = region.contains(step.to());
                yield t.transition() == Transition.ENTER ? !before && after : before && !after;
            }
            case RegionInteraction t -> fact instanceof TriggerFact.Interaction i
                && map.regions().get(t.regionId()).contains(i.target());
            case ActorInteraction t -> fact instanceof TriggerFact.Interaction i
                && t.actorId().equals(i.targetActorId());
            case SceneContinuation t -> fact instanceof TriggerFact.Continuation c
                && t.eventId().equals(c.eventId());
        };
    }

    public record Resources(long silver, Map<String, Integer> bag, Set<String> activeParty) {
        public Resources(long silver, Map<String, Integer> bag) {
            this(silver, bag, null);
        }

        public Resources {
            if (silver < 0) {
                throw new IllegalArgumentException("Negative wallet");
            }
            bag = Map.copyOf(bag);
            activeParty = activeParty == null ? null : Set.copyOf(activeParty);
        }
    }

    public static boolean conditionsHold(EventMap map, EventDefinition event, String actorId,
                                         Map<String, TilePosition> positions, Map<String, Boolean> flags) {
        return conditionsHold(map, event, actorId, positions, flags, null);
    }

    public static boolean conditionsHold(EventMap map, EventDefinition event, String actorId,
                                         Map<String, TilePosition> positions, Map<String, Boolean> flags,
                                         Resources resources) {
        return nonSpatialConditionsHold(event, flags, resources)
            && event.conditions().stream().filter(ActorInRegion.class::isInstance)
                .map(ActorInRegion.class::cast).allMatch(c -> positions.containsKey(actorId)
                    && map.regions().get(c.regionId()).contains(positions.get(actorId)));
    }

    /** Shared non-spatial eligibility for dispatch and exploration markers. Absent resource context fails closed. */
    public static boolean nonSpatialConditionsHold(EventDefinition event, Map<String, Boolean> flags,
                                                   Resources resources) {
        return event.conditions().stream().allMatch(condition -> switch (condition) {
            case FlagCondition c -> flags.getOrDefault(c.flagId(), false) == c.expected();
            case ActorInRegion ignored -> true;
            case MoneyCondition c -> resources != null
                && (resources.silver() >= c.amount()) == c.atLeast();
            case ItemCondition c -> resources != null
                && (resources.bag().getOrDefault(c.itemId(), 0) >= c.quantity()) == c.atLeast();
            case PartyMemberCondition c -> resources != null && resources.activeParty() != null
                && resources.activeParty().contains(c.characterId()) == c.expected();
        });
    }
}
