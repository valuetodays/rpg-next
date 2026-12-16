package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.Objects;

/** Immutable committed movement or discrete interaction fact in one map load. */
public sealed interface TriggerFact permits TriggerFact.Step, TriggerFact.Interaction, TriggerFact.Continuation {
    long mapLoadId();
    String actorId();

    record Continuation(long mapLoadId, String eventId) implements TriggerFact {
        public Continuation {
            EventDefinition.requireId(eventId);
        }

        @Override public String actorId() { return EventMap.PLAYER_ID; }
    }

    record Step(long mapLoadId, String actorId, TilePosition from, TilePosition to) implements TriggerFact {
        public Step {
            EventDefinition.requireId(actorId);
            Objects.requireNonNull(from);
            Objects.requireNonNull(to);
            long distance = Math.abs((long) from.x() - to.x()) + Math.abs((long) from.y() - to.y());
            if (distance != 1) {
                throw new IllegalArgumentException("Not a cardinal grid step");
            }
        }
    }

    /** Target actor ID may be null for a static or empty front tile. */
    record Interaction(long mapLoadId, String actorId, TilePosition origin,
                       TilePosition target, String targetActorId) implements TriggerFact {
        public Interaction {
            EventDefinition.requireId(actorId);
            Objects.requireNonNull(origin);
            Objects.requireNonNull(target);
            long distance = Math.abs((long) origin.x() - target.x()) + Math.abs((long) origin.y() - target.y());
            if (distance != 1) {
                throw new IllegalArgumentException("Not an adjacent interaction");
            }
            if (targetActorId != null) {
                EventDefinition.requireId(targetActorId);
            }
        }
    }
}
