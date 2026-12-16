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

    private final Map<String, Boolean> flags = new HashMap<>();
    private final Set<EventKey> completed = new HashSet<>();

    void restore(Map<String, Boolean> savedFlags, Set<EventKey> savedCompleted) {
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
        flags.put(id, value);
    }

    void commitFlags(EventDefinition.CommitFlags commit) {
        for (var entry : commit.expected().entrySet()) {
            if (flag(entry.getKey()) != entry.getValue()) {
                throw new IllegalStateException("Story transition guard rejected: " + entry.getKey());
            }
        }
        flags.putAll(commit.updates());
    }

    boolean completed(EventKey key) {
        return completed.contains(key);
    }

    void markCompleted(EventKey key) {
        completed.add(key);
    }
}
