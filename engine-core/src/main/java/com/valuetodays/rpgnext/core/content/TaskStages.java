package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.StoryStateCondition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Ordered groups, derived entirely from plot flags. */
public record TaskStages(String start, String failure, List<Stage> stages) {
    public enum Rule { ALL, ANY, ONE }
    enum State { NOT_STARTED, ACTIVE, COMPLETE, FAILED }
    record View(State state, int stage, List<String> pending) {
        View {
            pending = List.copyOf(pending);
        }
    }

    public record Stage(Rule rule, List<String> flags) {
        public Stage {
            Objects.requireNonNull(rule);
            flags = List.copyOf(flags);
            if (flags.isEmpty()) {
                throw new IllegalArgumentException("Empty stage");
            }
        }
    }

    public TaskStages {
        stages = List.copyOf(stages);
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("Missing stages");
        }
        var ids = new HashSet<String>();
        if (start != null) {
            register(ids, start);
        }
        if (failure != null) {
            register(ids, failure);
        }
        for (var stage : stages) {
            stage.flags().forEach(id -> register(ids, id));
        }
    }

    private static void register(Set<String> ids, String id) {
        if (id.isBlank() || !ids.add(id)) {
            throw new IllegalArgumentException("Invalid or repeated flag: " + id);
        }
    }

    Set<String> owned() {
        var result = new HashSet<String>();
        if (start != null) {
            result.add(start);
        }
        if (failure != null) {
            result.add(failure);
        }
        stages.forEach(s -> result.addAll(s.flags()));
        return Set.copyOf(result);
    }

    // Prove each possible write against a complete precondition. GameProgress rechecks it at commit.
    void validateWriters(EventCatalog catalog, StoryJournal.Task task) {
        var keys = owned();
        var unwritten = new HashSet<>(keys);
        for (var map : catalog.maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (java.util.Collections.disjoint(keys, EventDefinition.writtenFlags(action))) {
                        continue;
                    }
                    if (!(action instanceof EventDefinition.CommitFlags commit)
                        || !keys.containsAll(commit.updates().keySet())
                        || !commit.expected().keySet().containsAll(keys)
                        || event.actions().stream().anyMatch(a -> a != action && !(a instanceof EventDefinition.Say))) {
                        throw new IllegalArgumentException("Unsafe staged task writer: " + event.id());
                    }
                    for (var entry : commit.expected().entrySet()) {
                        var guard = new EventDefinition.FlagCondition(entry.getKey(), entry.getValue());
                        if (!event.conditions().contains(guard)) {
                            throw new IllegalArgumentException("Missing task guard: " + event.id() + "/" + entry.getKey());
                        }
                    }
                    validateTaskConditions(task, event, commit.expected());
                    var projected = new HashMap<>(commit.expected());
                    projected.putAll(commit.updates());
                    advance(commit.expected(), projected);
                    unwritten.removeAll(commit.updates().keySet());
                }
            }
        }
        if (!unwritten.isEmpty()) {
            throw new IllegalArgumentException("Missing staged task writers: " + unwritten);
        }
    }

    // Complete guards pin down this task only. Nested alternatives are not mandatory conditions.
    private static void validateTaskConditions(StoryJournal.Task task, EventDefinition event,
                                               Map<String, Boolean> expected) {
        for (var condition : event.conditions()) {
            boolean impossible = switch (condition) {
                case StoryStateCondition.TaskStateCondition c -> c.taskId().equals(task.id())
                    && task.view(expected).state() != c.expected();
                case StoryStateCondition.TaskStageCondition c -> c.taskId().equals(task.id())
                    && task.activeStage(expected) != c.step();
                default -> false;
            };
            if (impossible) {
                throw new IllegalArgumentException("Contradictory staged task condition: " + event.id()
                    + "/" + task.id() + " " + condition);
            }
        }
    }

    // Every validated edge sets at least one new flag and clears none. The graph is acyclic.
    private record Edge(Set<String> from, Set<String> to, boolean once) {}

    void validateHistory(EventCatalog catalog, Map<String, Boolean> flags, Set<EventKey> completed) {
        var keys = owned();
        var edges = new ArrayList<Edge>();
        int required = 0;
        for (var map : catalog.maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (!(action instanceof EventDefinition.CommitFlags commit)
                        || java.util.Collections.disjoint(keys, commit.updates().keySet())) {
                        continue;
                    }
                    boolean once = event.repeat() == EventDefinition.Repeat.ONCE;
                    if (once) {
                        if (!completed.contains(new EventKey(map.id(), event.id()))) {
                            continue;
                        }
                        required++;
                    }
                    var from = enabled(keys, commit.expected());
                    var to = new HashSet<>(from);
                    to.addAll(commit.updates().keySet());
                    edges.add(new Edge(from, Set.copyOf(to), once));
                }
            }
        }
        // A valid path must account for every recorded ONCE writer on this task.
        edges.sort(Comparator.comparingInt(edge -> edge.from().size()));
        var best = new HashMap<Set<String>, Integer>();
        best.put(Set.of(), 0);
        for (var edge : edges) {
            Integer count = best.get(edge.from());
            if (count != null) {
                best.merge(edge.to(), count + (edge.once() ? 1 : 0), Math::max);
            }
        }
        if (best.getOrDefault(enabled(keys, flags), -1) != required) {
            throw new IllegalArgumentException("Inconsistent staged task history: " + keys);
        }
    }

    private static Set<String> enabled(Set<String> keys, Map<String, Boolean> flags) {
        var result = new HashSet<>(keys);
        result.removeIf(id -> !flags.getOrDefault(id, false));
        return Set.copyOf(result);
    }

    View view(Map<String, Boolean> flags) {
        boolean started = start == null || flags.getOrDefault(start, false);
        boolean failed = failure != null && flags.getOrDefault(failure, false);
        if (!started && failed) {
            throw new IllegalArgumentException("Failure before start");
        }
        View active = null;
        int number = 0;
        for (var stage : stages) {
            number++;
            var missing = stage.flags().stream().filter(id -> !flags.getOrDefault(id, false)).toList();
            int count = stage.flags().size() - missing.size();
            if (count > 0 && (!started || active != null)) {
                throw new IllegalArgumentException("Premature objective in stage " + number);
            }
            if (stage.rule() == Rule.ONE && count > 1) {
                throw new IllegalArgumentException("Conflicting choices in stage " + number);
            }
            boolean satisfied = stage.rule() == Rule.ALL ? missing.isEmpty() : count > 0;
            if (!satisfied && active == null) {
                active = new View(State.ACTIVE, number, missing);
            }
        }
        if (!started) {
            return new View(State.NOT_STARTED, 0, List.of());
        }
        if (active == null && failed) {
            throw new IllegalArgumentException("Completion conflicts with failure");
        }
        if (failed) {
            return new View(State.FAILED, 0, List.of());
        }
        return active == null ? new View(State.COMPLETE, 0, List.of()) : active;
    }

    /** One logical commit. Restoring an earlier save is a separate operation. */
    View advance(Map<String, Boolean> before, Map<String, Boolean> after) {
        var previous = view(before);
        var next = view(after);
        if (start != null) {
            checkChange(before, after, start, previous.state() == State.NOT_STARTED);
        }
        if (failure != null) {
            checkChange(before, after, failure, previous.state() == State.ACTIVE);
        }
        for (var stage : stages) {
            for (var id : stage.flags()) {
                checkChange(before, after, id, previous.pending().contains(id) && next.state() != State.FAILED);
            }
        }
        return next;
    }

    private static void checkChange(Map<String, Boolean> before, Map<String, Boolean> after,
                                    String id, boolean canSet) {
        boolean old = before.getOrDefault(id, false);
        boolean value = after.getOrDefault(id, false);
        if (old != value && (old || !canSet)) {
            throw new IllegalArgumentException("Invalid task transition: " + id);
        }
    }
}
