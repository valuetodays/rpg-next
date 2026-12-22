package com.valuetodays.rpgnext.core.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ordered story-scope preferences, independent of party and combat order.
 * Only the session roster decides which permanent character identities are active.
 */
final class MapLeaderState {
    private final List<GameSave.LeaderScope> assignments;

    MapLeaderState() {
        this(List.of());
    }

    private MapLeaderState(List<GameSave.LeaderScope> assignments) {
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
        next.add(new GameSave.LeaderScope(scope, identity));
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

    List<GameSave.LeaderScope> savedAssignments() {
        return assignments;
    }

    static MapLeaderState restore(List<GameSave.LeaderScope> saved, List<String> activeParty) {
        var names = new java.util.HashSet<String>();
        for (var assignment : saved) {
            if (!names.add(assignment.scope()) || !activeParty.contains(assignment.identity())) {
                throw new IllegalArgumentException("Duplicate scope or inactive saved map leader");
            }
        }
        return new MapLeaderState(saved);
    }

    boolean hasAssignments() {
        return !assignments.isEmpty();
    }

    private static void requireScope(String scope) {
        new com.valuetodays.rpgnext.core.event.EventDefinition.RestoreMapLeader(scope);
    }
}

