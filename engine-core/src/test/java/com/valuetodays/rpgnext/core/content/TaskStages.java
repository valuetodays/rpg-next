package com.valuetodays.rpgnext.core.content;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** F22.01 executable design. The production journal and its save contract are unchanged. */
record TaskStages(String start, String failure, List<Stage> stages) {
    enum Rule { ALL, ANY, ONE }
    enum State { NOT_STARTED, ACTIVE, COMPLETE, FAILED }
    record View(State state, int stage, List<String> pending) {
        View {
            pending = List.copyOf(pending);
        }
    }

    record Stage(Rule rule, List<String> flags) {
        Stage {
            Objects.requireNonNull(rule);
            flags = List.copyOf(flags);
            if (flags.isEmpty()) {
                throw new IllegalArgumentException("Empty stage");
            }
        }
    }

    TaskStages {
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
