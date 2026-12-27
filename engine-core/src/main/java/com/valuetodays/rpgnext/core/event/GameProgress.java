package com.valuetodays.rpgnext.core.event;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Game-session state, shared by successive map runtimes. No disk persistence. */
public final class GameProgress {
    public record EventKey(String mapId, String eventId) {
        public EventKey {
            EventDefinition.requireId(mapId);
            EventDefinition.requireId(eventId);
        }
    }

    private final java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit;

    public GameProgress() {
        this(flags -> {});
    }

    GameProgress(java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit) {
        this(beforeFlagCommit, StoryVariables.EMPTY);
    }

    private final StoryVariables schema;
    private Map<String, Integer> variables;

    GameProgress(java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit, StoryVariables schema) {
        this.beforeFlagCommit = java.util.Objects.requireNonNull(beforeFlagCommit);
        this.schema = schema;
        this.variables = schema.restore(Map.of());
    }

    public Map<String, Integer> variables() {
        return variables;
    }

    void change(StoryVariables.Change change) {
        variables = schema.apply(variables, change);
    }

    private final Map<String, Boolean> flags = new HashMap<>();
    private final Set<EventKey> completed = new HashSet<>();

    void restore(Map<String, Boolean> savedFlags, Set<EventKey> savedCompleted) {
        restore(savedFlags, savedCompleted, Map.of());
    }

    void restore(Map<String, Boolean> savedFlags, Set<EventKey> savedCompleted, Map<String, Integer> savedVariables) {
        variables = schema.restore(savedVariables);
        flags.clear();
        flags.putAll(savedFlags);
        completed.clear();
        completed.addAll(savedCompleted);
    }

    public Map<String, Boolean> flags() {
        return Map.copyOf(flags);
    }

    public Set<EventKey> completedOnce() {
        return Set.copyOf(completed);
    }

    public boolean flag(String id) {
        return flags.getOrDefault(id, false);
    }

    void setFlag(String id, boolean value) {
        applyFlags(Map.of(id, value));
    }

    void commitFlags(EventDefinition.CommitFlags commit) {
        for (var entry : commit.expected().entrySet()) {
            if (flag(entry.getKey()) != entry.getValue()) {
                throw new IllegalStateException("Story transition guard rejected: " + entry.getKey());
            }
        }
        applyFlags(commit.updates());
    }

    private void applyFlags(Map<String, Boolean> updates) {
        var projected = new HashMap<>(flags);
        projected.putAll(updates);
        // A rejected prospective state never publishes any of its flags.
        beforeFlagCommit.accept(Map.copyOf(projected));
        flags.putAll(updates);
    }

    boolean completed(EventKey key) {
        return completed.contains(key);
    }

    void markCompleted(EventKey key) {
        completed.add(key);
    }
}
