package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementResult;
import com.valuetodays.rpgnext.core.MovementState;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Active-map routine cursors. The coordinator owns elapsed time and event priority. */
final class NpcRoutineRuntime {
    private static final double RETRY_SECONDS = .25;

    private static final class Cursor {
        int index;
        double remaining;
    }

    private final EventMap map;
    private final List<String> actors;
    private final Map<String, Set<TilePosition>> keepClear = new HashMap<>();
    private final Map<String, Cursor> cursors = new HashMap<>();
    private final Set<String> inFlight = new HashSet<>();

    NpcRoutineRuntime(EventMap map, EventCatalog catalog) {
        this.map = map;
        actors = map.npcRoutines().keySet().stream().sorted().toList();
        for (String actor : actors) {
            keepClear.put(actor, catalog.routineKeepClear(map, actor));
        }
    }

    void startReady(GridMovement movement, Map<String, Direction> facing,
                    java.util.function.BiPredicate<String, WorldNpc.Crossing> cross) {
        if (actors.isEmpty()) {
            return;
        }
        var positions = movement.positions();
        cursors.keySet().retainAll(positions.keySet());
        for (String actor : actors) {
            if (!positions.containsKey(actor) || movement.state(actor) != MovementState.IDLE) {
                continue;
            }
            var cursor = cursors.computeIfAbsent(actor, ignored -> new Cursor());
            if (cursor.remaining > 0) {
                continue;
            }
            var steps = map.npcRoutines().get(actor).steps();
            // A positive WAIT in every cycle guarantees this bounded instant-action loop.
            for (int i = 0; i < steps.size(); i++) {
                var step = steps.get(cursor.index);
                if (step instanceof NpcRoutine.Move move) {
                    if (!movement.position(actor).equals(move.target())) {
                        startMove(actor, move, cursor, movement, facing);
                        break;
                    }
                } else if (step instanceof NpcRoutine.Cross crossing) {
                    var passage = crossing.passage();
                    if (!movement.position(actor).equals(passage.exit())) {
                        startMove(actor, new NpcRoutine.Move(passage.exit()), cursor, movement, facing);
                    } else if (!cross.test(actor, passage)) {
                        cursor.remaining = RETRY_SECONDS;
                    }
                    // Success removes this source actor/cursor; destination starts its own routine.
                    break;
                } else if (step instanceof NpcRoutine.Face face) {
                    facing.put(actor, face.direction());
                } else if (step instanceof NpcRoutine.Wait wait) {
                    cursor.remaining = wait.seconds();
                }
                cursor.index = (cursor.index + 1) % steps.size();
                if (cursor.remaining > 0) {
                    break;
                }
            }
        }
    }

    private void startMove(String actor, NpcRoutine.Move move, Cursor cursor,
                           GridMovement movement, Map<String, Direction> facing) {
        // Replan just one step at a settled boundary. Reservations arbitrate concurrent requests.
        Direction direction;
        var avoided = new HashSet<>(keepClear.get(actor));
        avoided.addAll(movement.reservations().keySet());
        try {
            var route = SceneBlocking.plan(map, movement.positions(),
                new EventDefinition.WalkTo(actor, List.of(move.target()), 1), avoided, movement::isWalkable);
            direction = route.getFirst().direction();
        } catch (IllegalStateException blocked) {
            // No route currently exists. Do not skip the waypoint or teleport.
            cursor.remaining = RETRY_SECONDS;
            return;
        }
        var attempt = movement.move(actor, direction);
        if (attempt.result() == MovementResult.ACCEPTED) {
            facing.put(actor, direction);
            inFlight.add(actor);
            return;
        }
        cursor.remaining = RETRY_SECONDS;
    }

    NpcRoutine.CursorState cursor(String actor) {
        var cursor = cursors.get(actor);
        return cursor == null ? NpcRoutine.CursorState.START : new NpcRoutine.CursorState(cursor.index, cursor.remaining);
    }

    void restoreCursor(String actor, NpcRoutine.CursorState saved) {
        NpcRoutine.validateCursor(map.npcRoutines().get(actor), saved);
        if (map.npcRoutines().containsKey(actor)) {
            var cursor = new Cursor();
            cursor.index = saved.index();
            cursor.remaining = saved.remaining();
            cursors.put(actor, cursor);
        }
    }

    boolean settled() {
        return inFlight.isEmpty();
    }

    boolean inFlight(String actor) {
        return inFlight.contains(actor);
    }

    void removed(String actor) {
        cursors.remove(actor);
        inFlight.remove(actor);
    }

    /** True only for a routine reservation; its arrival cannot admit a story trigger. */
    boolean completed(String actor) {
        return inFlight.remove(actor);
    }

    List<String> waiting(GridMovement movement) {
        if (cursors.isEmpty()) {
            return List.of();
        }
        var positions = movement.positions();
        return actors.stream().filter(actor -> positions.containsKey(actor)
            && movement.state(actor) == MovementState.IDLE && cursors.containsKey(actor)
            && cursors.get(actor).remaining > 0).toList();
    }

    double remainingWait(List<String> waiting) {
        return waiting.stream().mapToDouble(actor -> cursors.get(actor).remaining).min()
            .orElse(Double.POSITIVE_INFINITY);
    }

    void advanceWait(List<String> waiting, double elapsed) {
        for (String actor : waiting) {
            var cursor = cursors.get(actor);
            cursor.remaining = Math.max(0, cursor.remaining - elapsed);
        }
    }
}
