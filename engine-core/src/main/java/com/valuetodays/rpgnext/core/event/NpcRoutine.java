package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.List;
import java.util.Objects;

/** Immutable, map-local daily behavior; independent of event commands and narrative flags. */
public record NpcRoutine(List<Step> steps) {
    public sealed interface Step permits Move, Wait, Face {}

    /** Absolute destination; movement still uses normal cardinal reservations. */
    public record Move(TilePosition target) implements Step {
        public Move {
            Objects.requireNonNull(target);
        }
    }

    public record Wait(double seconds) implements Step {
        public Wait {
            if (!Double.isFinite(seconds) || seconds < .05 || seconds > 60) {
                throw new IllegalArgumentException("NPC routine WAIT must be 0.05..60 seconds");
            }
        }
    }

    public record Face(Direction direction) implements Step {
        public Face {
            Objects.requireNonNull(direction);
        }
    }

    public NpcRoutine {
        steps = List.copyOf(steps);
        if (steps.isEmpty() || steps.size() > 64 || steps.stream().noneMatch(Wait.class::isInstance)) {
            throw new IllegalArgumentException("NPC routine requires 1..64 steps and a positive WAIT");
        }
    }
}
