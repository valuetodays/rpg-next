package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.List;
import java.util.Objects;

/** Immutable, map-local daily behavior; independent of event commands and narrative flags. */
public record NpcRoutine(List<Step> steps) {
    public sealed interface Step permits Move, Wait, Face, Cross {}

    /** Index of next operation and remaining WAIT/retry time at a settled movement boundary. */
    public record CursorState(int index, double remaining) {
        public static final CursorState START = new CursorState(0, 0);

        public CursorState {
            if (index < 0 || index >= 64 || !Double.isFinite(remaining) || remaining < 0 || remaining > 60) {
                throw new IllegalArgumentException("Invalid NPC routine cursor");
            }
        }
    }

    static void validateCursor(NpcRoutine routine, CursorState cursor) {
        if (routine == null ? !CursorState.START.equals(cursor) : cursor.index() >= routine.steps().size()) {
            throw new IllegalArgumentException("Cursor differs from authored NPC routine");
        }
        if (routine != null && routine.steps().getLast() instanceof Cross cross && cross.offscreenReturn()) {
            var wait = (Wait) routine.steps().getFirst();
            if (cursor.index() == 0 && cursor.remaining() != 0
                || cursor.index() == 1 && cursor.remaining() > Math.max(wait.seconds(), .25)) {
                throw new IllegalArgumentException("Invalid offscreen return cursor");
            }
        }
    }

    /** Absolute destination; movement still uses normal cardinal reservations. */
    public record Move(TilePosition target) implements Step {
        public Move {
            Objects.requireNonNull(target);
        }
    }

    /** Walk to the declared exit, then retry the atomic crossing until the destination is free. */
    public record Cross(WorldNpc.Crossing passage, boolean offscreenReturn) implements Step {
        public Cross(WorldNpc.Crossing passage) {
            this(passage, false);
        }

        public Cross {
            Objects.requireNonNull(passage);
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
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i) instanceof Cross cross && cross.offscreenReturn()
                && (steps.size() != 2 || !(steps.getFirst() instanceof Wait) || i != 1)) {
                throw new IllegalArgumentException("Offscreen return requires exactly WAIT;CROSS_RETURN");
            }
            if (steps.get(i) instanceof Cross && i != steps.size() - 1) {
                throw new IllegalArgumentException("NPC crossing must be the final local routine step");
            }
        }
    }
}
