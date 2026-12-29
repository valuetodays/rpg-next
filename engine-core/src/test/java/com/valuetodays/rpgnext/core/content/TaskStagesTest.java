package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.core.content.TaskStages.*;
import static org.junit.jupiter.api.Assertions.*;

class TaskStagesTest {
    private static final List<String> IDS = List.of("start", "a", "b", "east", "west", "done", "failed");
    private static final TaskStages TASK = new TaskStages("start", "failed", List.of(
        new Stage(Rule.ALL, List.of("a", "b")), new Stage(Rule.ONE, List.of("east", "west")),
        new Stage(Rule.ALL, List.of("done"))));

    private static Map<String, Boolean> flags(String... ids) {
        var values = new HashMap<String, Boolean>();
        for (var id : ids) {
            values.put(id, true);
        }
        return Map.copyOf(values);
    }

    @Test void parallelObjectivesConvergeWithoutSkippingStages() {
        var start = flags("start");
        assertEquals(List.of("a", "b"), TASK.advance(Map.of(), start).pending());
        var both = flags("start", "a", "b");
        for (var first : List.of("a", "b")) {
            var partial = flags("start", first);
            assertEquals(List.of(first.equals("a") ? "b" : "a"), TASK.advance(start, partial).pending());
            assertEquals(new View(State.ACTIVE, 2, List.of("east", "west")), TASK.advance(partial, both));
            assertThrows(IllegalArgumentException.class,
                () -> TASK.advance(partial, flags("start", "a", "b", "east")));
        }
        assertEquals(TASK.view(both), TASK.advance(start, both));
    }

    @Test void inclusiveAlternativesAndExclusiveBranchesDiffer() {
        var either = new TaskStages(null, null, List.of(new Stage(Rule.ANY, List.of("east", "west"))));
        assertEquals(State.COMPLETE, either.advance(Map.of(), flags("east", "west")).state());
        assertEquals(State.COMPLETE, either.view(flags("west")).state());
        var ready = flags("start", "a", "b");
        var east = flags("start", "a", "b", "east");
        assertEquals(List.of("done"), TASK.advance(ready, east).pending());
        assertThrows(IllegalArgumentException.class, () -> TASK.view(flags("start", "a", "b", "east", "west")));
        assertThrows(IllegalArgumentException.class, () -> TASK.advance(east, flags("start", "a", "b", "west")));
        assertEquals(State.COMPLETE, TASK.advance(east, flags("start", "a", "b", "east", "done")).state());
    }

    @Test void terminalStatesAreStableAndUnrelatedChangesAreIgnored() {
        var active = flags("start", "a");
        var failed = flags("start", "a", "failed");
        assertEquals(new View(State.FAILED, 0, List.of()), TASK.advance(active, failed));
        assertEquals(TASK.view(failed), TASK.advance(failed, flags("start", "a", "failed", "unrelated")));
        assertThrows(IllegalArgumentException.class, () -> TASK.advance(failed, active));
        assertThrows(IllegalArgumentException.class, () -> TASK.advance(active, flags("start", "a", "b", "failed")));
        var complete = flags("start", "a", "b", "west", "done");
        assertEquals(TASK.view(complete), TASK.advance(complete, complete));
        assertThrows(IllegalArgumentException.class, () -> TASK.advance(complete, active));
    }

    @Test void malformedDefinitionsAreRejected() {
        var stage = new Stage(Rule.ALL, List.of("a"));
        assertThrows(IllegalArgumentException.class, () -> new Stage(Rule.ALL, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TaskStages(null, null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TaskStages("a", null, List.of(stage)));
        assertThrows(IllegalArgumentException.class, () -> new TaskStages("start", "start", List.of(stage)));
        assertThrows(IllegalArgumentException.class, () -> new TaskStages(null, null, List.of(stage, stage)));
        assertThrows(IllegalArgumentException.class, () -> new TaskStages(null, " ", List.of(stage)));
    }

    @Test void allFlagCombinationsSurviveDiskRoundTripOrFailSemanticValidation(@TempDir Path root)
            throws Exception {
        GameSave base;
        try (var reader = new InputStreamReader(ContentLoader.class.getResourceAsStream("/content/prologue.properties"),
                StandardCharsets.UTF_8)) {
            var game = new GameSession(ContentLoader.load(reader));
            game.newGame();
            base = game.snapshot();
        }
        var w = base.world();
        var path = root.resolve("task.sav");
        var counts = new HashMap<State, Integer>();
        int rejected = 0;
        for (int mask = 0; mask < 128; mask++) {
            var values = new HashMap<String, Boolean>();
            for (int bit = 0; bit < IDS.size(); bit++) {
                values.put(IDS.get(bit), (mask & (1 << bit)) != 0);
            }
            var world = new RuntimeCoordinator.Snapshot(w.mapId(), w.positions(), w.facing(), values,
                w.completedOnce(), w.completedPerLoad(), w.worldNpcs(), w.localRoutines(), w.variables());
            var save = new GameSave(world, base.characters(), base.bag(), base.silver(), base.leaderScopes());
            SaveFile.write(path, save);
            var restored = SaveFile.read(path);
            assertEquals(save, restored);
            var read = restored.world().flags();
            int choices = Integer.bitCount(mask & 24);
            boolean valid = mask == 0 || ((mask & 1) != 0 && choices <= 1
                && (choices == 0 || (mask & 6) == 6)
                && ((mask & 32) == 0 || choices == 1 && (mask & 64) == 0));
            if (!valid) {
                assertThrows(IllegalArgumentException.class, () -> TASK.view(read), "mask " + mask);
                rejected++;
                continue;
            }
            var view = TASK.view(read);
            assertEquals(TASK.view(values), view);
            counts.merge(view.state(), 1, Integer::sum);
        }
        assertEquals(Map.of(State.NOT_STARTED, 1, State.ACTIVE, 6, State.FAILED, 6, State.COMPLETE, 2), counts);
        assertEquals(113, rejected);
        System.out.println("F22_TASK disk=128 valid=15 rejected=113");
    }

    @Test void everyReachableTransitionMatchesTheExplicitGraph() {
        var edges = Map.of(0, Set.of(1), 1, Set.of(3, 5, 7, 65),
            3, Set.of(7, 67), 5, Set.of(7, 69), 7, Set.of(15, 23, 71),
            15, Set.of(47, 79), 23, Set.of(55, 87));
        var nodes = new java.util.TreeMap<Integer, Map<String, Boolean>>();
        for (int mask : List.of(0, 1, 3, 5, 7, 15, 23, 47, 55, 65, 67, 69, 71, 79, 87)) {
            var values = new HashMap<String, Boolean>();
            for (int bit = 0; bit < IDS.size(); bit++) {
                if ((mask & (1 << bit)) != 0) {
                    values.put(IDS.get(bit), true);
                }
            }
            nodes.put(mask, Map.copyOf(values));
        }
        int accepted = 0;
        for (var from : nodes.entrySet()) {
            for (var to : nodes.entrySet()) {
                String label = from.getKey() + " -> " + to.getKey();
                if (from.equals(to) || edges.getOrDefault(from.getKey(), Set.of()).contains(to.getKey())) {
                    assertEquals(TASK.view(to.getValue()), TASK.advance(from.getValue(), to.getValue()), label);
                    accepted++;
                } else {
                    assertThrows(IllegalArgumentException.class,
                        () -> TASK.advance(from.getValue(), to.getValue()), label);
                }
            }
        }
        assertEquals(31, accepted);
        System.out.println("F22_TASK transitions=225 accepted=31 rejected=194");
    }

    @Test void legacyLinearTasksKeepTheirExistingContract() {
        var legacy = new StoryJournal.Task("linear", "Linear", false, "start",
            List.of(new StoryJournal.Step("a", "First"), new StoryJournal.Step("b", "Second")));
        assertThrows(IllegalArgumentException.class, () -> legacy.view(flags("start", "b")));
        assertEquals("Second", legacy.view(flags("start", "a")).objective());
        assertEquals(StoryJournal.TaskState.COMPLETE, legacy.view(flags("start", "a", "b")).state());
    }
}
