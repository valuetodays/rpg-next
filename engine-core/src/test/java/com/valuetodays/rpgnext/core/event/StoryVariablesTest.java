package com.valuetodays.rpgnext.core.event;

import java.util.*;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.event.StoryVariables.*;
import static com.valuetodays.rpgnext.core.event.StoryVariables.Operation.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryVariablesTest {
    private final Definition visits = new Definition(1, 0, 2);
    private final StoryVariables schema = new StoryVariables(Map.of("visits", visits,
        "score", new Definition(0, Integer.MIN_VALUE, Integer.MAX_VALUE)));

    @Test void declarationsHaveStableBoundedIdentifiersAndRange() {
        for (var id : List.of("A", "_x", "1", "bad-id", "好", "a".repeat(65))) {
            assertThrows(IllegalArgumentException.class, () -> new StoryVariables(Map.of(id, visits)));
        }
        requireId("a".repeat(64));
        assertThrows(IllegalArgumentException.class, () -> new Definition(3, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new Definition(-1, 0, 1));
        var big = new HashMap<String, Definition>();
        for (int i = 0; i < LIMIT; i++) {
            big.put("v" + i, visits);
        }
        assertEquals(LIMIT, new StoryVariables(big).definitions().size());
        big.put("overflow", visits);
        assertThrows(IllegalArgumentException.class, () -> new StoryVariables(big));
    }

    @Test void comparisonBoundariesAndConstantDetection() {
        for (var token : List.of("==", "!=", "<", "<=", ">", ">=")) {
            var op = Comparison.parse(token);
            assertEquals(List.of("==", "<=", ">=").contains(token), op.test(-2, -2));
            assertEquals(List.of("!=", "<", "<=").contains(token), op.test(Integer.MIN_VALUE, Integer.MAX_VALUE));
            assertEquals(List.of("!=", ">", ">=").contains(token), op.test(4, -1));
            assertTrue(op.constant(visits, 3));
            assertFalse(op.constant(visits, 1));
        }
        assertThrows(IllegalArgumentException.class, () -> Comparison.parse("="));
    }

    @Test void arithmeticIsCheckedBeforePublishingEvenAtIntegerLimits() {
        var old = schema.restore(Map.of());
        var high = schema.apply(old, new Change("score", ADD_VAR, Integer.MAX_VALUE));
        var low = schema.apply(old, new Change("score", SET_VAR, Integer.MIN_VALUE));
        assertThrows(IllegalArgumentException.class, () -> schema.apply(high, new Change("score", ADD_VAR, 1)));
        assertThrows(IllegalArgumentException.class, () -> schema.apply(low, new Change("score", SUB_VAR, 1)));
        assertThrows(IllegalArgumentException.class, () -> schema.apply(old, new Change("visits", SUB_VAR, 2)));
        assertThrows(IllegalArgumentException.class, () -> schema.validate(new Change("visits", SET_VAR, 5)));
        assertThrows(IllegalArgumentException.class, () -> new Change("visits", ADD_VAR, -1));
        assertThrows(IllegalArgumentException.class, () -> new Change("visits", SUB_VAR, -1));
        assertSame(old, schema.apply(old, new Change("visits", SET_VAR, 1)));
        assertSame(old, schema.apply(old, new Change("visits", ADD_VAR, 0)));
        assertEquals(0, schema.apply(old, new Change("visits", SUB_VAR, 1)).get("visits"));
        assertEquals(Map.of("visits", 1, "score", 0), old);
    }

    @Test void worldSnapshotsCarryImmutableCounterValuesBetweenIndependentSessions() {
        var map = new EventMap("field", new com.valuetodays.rpgnext.core.CollisionMap(
            new com.valuetodays.rpgnext.core.TileMap(3, 3, 32), Set.of()),
            new com.valuetodays.rpgnext.core.TilePosition(1, 1), Map.of(), Map.of(), List.of());
        var plain = new EventCatalog(Map.of(map.id(), map));
        var chapter = new EventCatalog(plain.maps(), schema);
        var old = new RuntimeCoordinator(plain, map.id()).snapshot();
        var game = RuntimeCoordinator.restore(chapter, old);
        var before = game.snapshot();
        game.progress().change(new Change("visits", ADD_VAR, 1));
        assertEquals(1, before.variables().get("visits"));
        assertEquals(2, game.snapshot().variables().get("visits"));
        assertEquals(game.snapshot(), RuntimeCoordinator.restore(chapter, game.snapshot()).snapshot());
        assertThrows(IllegalArgumentException.class, () -> RuntimeCoordinator.restore(plain, game.snapshot()));
        assertEquals(1, new RuntimeCoordinator(chapter, map.id()).progress().variables().get("visits"));
        assertTrue(old.variables().isEmpty());
    }

    @Test void restorePreservesExplicitZeroInitializesNewAndRefusesDroppedOrOutOfRange() {
        var restored = schema.restore(Map.of("visits", 0));
        assertEquals(Map.of("visits", 0, "score", 0), restored);
        assertThrows(UnsupportedOperationException.class, () -> restored.put("visits", 1));
        assertThrows(IllegalArgumentException.class, () -> schema.restore(Map.of("removed", 0)));
        assertThrows(IllegalArgumentException.class, () -> schema.restore(Map.of("visits", 3)));
        assertThrows(IllegalArgumentException.class, () -> EMPTY.restore(restored));
    }
}
