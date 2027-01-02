package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

/** F34. Observe isolated costs without imposing a latency threshold on shared runners. */
class DispatchScaleTest {
    private static final TilePosition HERE = new TilePosition(1, 0);
    private static final TriggerFact.Step STEP = new TriggerFact.Step(1, "player", new TilePosition(0, 0), HERE);
    private static final Map<String, TilePosition> POSITIONS = Map.of("player", HERE);
    private static volatile Object sink;

    private static EventMap map(List<EventDefinition> events) {
        return new EventMap("scale", new CollisionMap(new TileMap(4, 4, 32), Set.of()),
            STEP.from(), Map.of(), Map.of("hit", GridRegion.tile("hit", HERE),
                "miss", GridRegion.tile("miss", new TilePosition(3, 3))), events);
    }

    private static void measure(String name, Supplier<?> work) {
        var bean = ManagementFactory.getThreadMXBean();
        var meter = bean instanceof com.sun.management.ThreadMXBean m && m.isThreadAllocatedMemorySupported()
            && m.isThreadAllocatedMemoryEnabled() ? m : null;
        long[] times = new long[101];
        long[] bytes = new long[times.length];
        for (int i = 0; i < 200; i++) {
            sink = work.get();
        }
        for (int i = 0; i < times.length; i++) {
            long before = meter == null ? 0 : meter.getCurrentThreadAllocatedBytes();
            long start = System.nanoTime();
            sink = work.get();
            times[i] = System.nanoTime() - start;
            bytes[i] = meter == null ? -1 : meter.getCurrentThreadAllocatedBytes() - before;
        }
        Arrays.sort(times);
        Arrays.sort(bytes);
        System.err.printf("F34 %s p50ns=%d p95ns=%d medianBytes=%d%n", name, times[50], times[95], bytes[50]);
    }

    @Test void totalAndHitCountVaryIndependently() {
        for (int total : List.of(50, 100, 500, 1000)) {
            for (int hits : total == 1000 ? List.of(1, 10, 100, 1000) : List.of(1)) {
                var events = new ArrayList<EventDefinition>();
                var expected = new ArrayList<String>();
                for (int i = 0; i < total; i++) {
                    String id = "e" + (1000 + i);
                    var trigger = new PositionTrigger(Transition.ENTER, i < hits ? "hit" : "miss");
                    events.add(new EventDefinition(id, List.of(trigger), List.of(), List.of(new ShowMessage(id)),
                        Eligibility.PLAYER, Repeat.REPEATABLE, i % 7, LockScope.NONE));
                }
                // Independent priority buckets with lexically ascending IDs, opposite to input order.
                for (int priority = 6; priority >= 0; priority--) {
                    for (int i = priority; i < hits; i += 7) {
                        expected.add("e" + (1000 + i));
                    }
                }
                Collections.reverse(events);
                var map = map(events);
                String name = "events=" + total + " hits=" + hits;
                assertEquals(expected, EventMatcher.candidates(map, STEP).stream().map(EventDefinition::id).toList());
                measure(name, () -> EventMatcher.candidates(map, STEP));
                assertEquals(expected, EventMatcher.candidates(map, STEP).stream().map(EventDefinition::id).toList());
                System.out.println("F34 " + name + " order=" + expected.hashCode());
            }
        }
    }

    @Test void conditionsOnOneSelectedEvent() {
        for (int count : List.of(1, 32, 256, 1000)) {
            var conditions = new ArrayList<Condition>();
            var flags = new HashMap<String, Boolean>();
            for (int i = 0; i < count; i++) {
                conditions.add(new FlagCondition("f" + i, true));
                flags.put("f" + i, true);
            }
            var event = new EventDefinition("gate", List.of(new PositionTrigger(Transition.ENTER, "hit")),
                conditions, List.of(new ShowMessage("pass")));
            var map = map(List.of(event));
            Supplier<Boolean> eligible = () -> EventMatcher.conditionsHold(map, event, "player", POSITIONS, flags);
            assertTrue(eligible.get());
            measure("conditions=" + count, eligible);
            flags.remove("f" + (count - 1));
            assertFalse(eligible.get());
        }
    }

    @Test void longDialogueConfirmsEveryLineInOrder() {
        for (int count : List.of(10, 100, 500, 1000)) {
            var lines = new ArrayList<Action>();
            for (int i = 0; i < count; i++) {
                lines.add(new Say("actor", "line" + i));
            }
            var scene = new EventDefinition("scene", List.of(new PositionTrigger(Transition.ENTER, "hit")),
                List.of(), lines, Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
            var map = map(List.of(scene));
            measure("dialogue=" + count, () -> play(map, lines));
            assertEquals(count, play(map, lines));
        }
    }

    private static int play(EventMap map, List<Action> lines) {
        var progress = new GameProgress();
        var scheduler = new EventScheduler(map, 1, progress, new SceneContext());
        scheduler.admit(STEP);
        scheduler.drain();
        for (Action expected : lines) {
            if (!expected.equals(scheduler.dialogue()) || !scheduler.confirm()) {
                throw new AssertionError("Unexpected dialogue at " + expected);
            }
            scheduler.drain();
        }
        if (scheduler.active() != null || !progress.completedOnce().contains(new GameProgress.EventKey("scale", "scene"))
                || scheduler.locked("player")) {
            throw new AssertionError("Incomplete scene");
        }
        return lines.size();
    }

    private static final class SceneContext implements EventContext {
        public Map<String, TilePosition> positions() { return POSITIONS; }
        public boolean idle(String actorId) { return true; }
        public boolean interactionValid(TriggerFact.Interaction fact) { return false; }
        public void acquireLocks(Set<String> ids) {}
        public void releaseLocks(Set<String> ids) {}
        public PreparedTransfer prepareTransfer(TransferMap action) {
            throw new AssertionError(action);
        }
    }
}
