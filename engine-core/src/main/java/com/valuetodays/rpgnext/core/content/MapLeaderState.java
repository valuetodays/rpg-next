package com.valuetodays.rpgnext.core.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ordered story-scope preferences, independent of party and combat order.
 * Only the session roster decides which permanent character identities are active.
 */
final class MapLeaderState {
    private record Assignment(String scope, String identity) {}

    private final List<Assignment> assignments;

    MapLeaderState() {
        this(List.of());
    }

    private MapLeaderState(List<Assignment> assignments) {
        this.assignments = List.copyOf(assignments);
    }

    Optional<String> current(List<String> activeParty) {
        for (int i = assignments.size() - 1; i >= 0; i--) {
            String identity = assignments.get(i).identity();
            if (activeParty.contains(identity)) {
                return Optional.of(identity);
            }
        }
        // The roster keeps its configured primary character first, even when leading changes.
        return activeParty.stream().findFirst();
    }

    MapLeaderState assign(String scope, String identity, List<String> activeParty) {
        requireScope(scope);
        if (identity == null || !activeParty.contains(identity)) {
            throw new IllegalArgumentException("Map leader must be an active character: " + identity);
        }
        var next = new ArrayList<>(assignments.stream().filter(a -> !a.scope().equals(scope)).toList());
        next.add(new Assignment(scope, identity));
        return new MapLeaderState(next);
    }

    MapLeaderState release(String scope) {
        requireScope(scope);
        return new MapLeaderState(assignments.stream().filter(a -> !a.scope().equals(scope)).toList());
    }

    /** A departed character loses all preferences permanently, even if later recruited again. */
    MapLeaderState retainActive(List<String> activeParty) {
        return new MapLeaderState(assignments.stream().filter(a -> activeParty.contains(a.identity())).toList());
    }

    boolean hasAssignments() {
        return !assignments.isEmpty();
    }

    private static void requireScope(String scope) {
        if (scope == null || scope.isBlank()) {
            throw new IllegalArgumentException("Map leader scope must not be blank");
        }
    }
}
