package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement;
import com.valuetodays.rpgnext.core.GridMovement.Attempt;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementState;
import java.util.HashMap;
import java.util.Map;

/** Frame/input adapter; the core alone validates and commits grid movement. */
final class MovementDriver {
    private final GridMovement movement;
    private final Map<String, Attempt> requests = new HashMap<>();
    private final Map<String, Attempt> completions = new HashMap<>();
    private Direction buffered;

    MovementDriver(GridMovement movement) {
        this.movement = movement;
    }

    Direction buffered() {
        return buffered;
    }

    Attempt lastRequest(String id) {
        return requests.get(id);
    }

    Attempt lastCompletion(String id) {
        return completions.get(id);
    }

    Attempt request(String id, Direction direction) {
        var attempt = movement.move(id, direction);
        requests.put(id, attempt);
        return attempt;
    }

    void playerInput(Direction pressed, Direction held) {
        if (movement.state("player") == MovementState.MOVING) {
            if (pressed != null) {
                buffered = pressed;
            }
            return;
        }
        // Held keys are already in fixed priority order; allow a quick tap as well.
        Direction direction = held != null ? held : pressed;
        if (direction != null) {
            request("player", direction);
        }
    }

    void advanceFrame(double seconds, Direction held) {
        double remaining = seconds;
        do {
            var step = movement.advanceToNextCompletion(remaining);
            remaining = step.remainingSeconds();
            boolean playerArrived = false;
            for (var completion : step.completions()) {
                completions.put(completion.entityId(), completion);
                if (completion.entityId().equals("player")) {
                    playerArrived = true;
                }
            }
            if (playerArrived) {
                Direction next = buffered != null ? buffered : held;
                buffered = null;
                if (next != null) {
                    request("player", next);
                }
            }
        } while (remaining > 0);
    }
}
