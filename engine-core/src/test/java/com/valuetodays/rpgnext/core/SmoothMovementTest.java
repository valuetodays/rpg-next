package com.valuetodays.rpgnext.core;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.MovementResult.*;

class SmoothMovementTest {
    private static TilePosition tile(int x, int y) {
        return new TilePosition(x, y);
    }

    private static GridMovement grid(Map<String, TilePosition> initial) {
        return new GridMovement(new CollisionMap(new TileMap(20, 10, 32), Set.of()), initial);
    }

    @Test void interpolationAndOccupancyCommitExactlyOnce() {
        var m = grid(Map.of("p", tile(1, 1)));
        assertEquals(MovementState.IDLE, m.state("p"));
        assertEquals(ACCEPTED, m.move("p", RIGHT).result());
        assertEquals(MovementState.MOVING, m.state("p"));
        assertEquals("p", m.occupantAt(tile(1, 1)));
        assertNull(m.occupantAt(tile(2, 1)));
        assertEquals("p", m.reservedBy(tile(2, 1)));
        assertEquals(new GroundAnchor(48, 48), m.renderAnchor("p"));
        assertTrue(m.advanceToNextCompletion(.05).completions().isEmpty());
        assertEquals(new GroundAnchor(56, 48), m.renderAnchor("p"));
        assertTrue(m.advanceToNextCompletion(.05).completions().isEmpty());
        assertEquals(new GroundAnchor(64, 48), m.renderAnchor("p"));
        assertEquals(tile(1, 1), m.position("p"));
        var step = m.advanceToNextCompletion(.4);
        assertEquals(.3, step.remainingSeconds(), 1e-12);
        assertEquals(1, step.completions().size());
        assertEquals(SUCCESS, step.completions().getFirst().result());
        assertEquals(tile(2, 1), m.position("p"));
        assertEquals(new GroundAnchor(80, 48), m.renderAnchor("p"));
        assertNull(m.occupantAt(tile(1, 1)));
        assertEquals("p", m.occupantAt(tile(2, 1)));
        assertTrue(m.reservations().isEmpty());
        assertNull(m.process("p"));
        assertEquals(MovementState.IDLE, m.state("p"));
        assertTrue(m.advanceToNextCompletion(10).completions().isEmpty());
    }

    @Test void firstReservationWinsAndSourceStaysBlocked() {
        var m = grid(Map.of("p", tile(1, 1), "n", tile(3, 1), "q", tile(1, 2)));
        assertEquals(ACCEPTED, m.move("p", RIGHT).result());
        var hit = m.move("n", LEFT);
        assertEquals(RESERVED_BLOCKED, hit.result());
        assertEquals("p", hit.blockingEntity());
        assertEquals(ENTITY_BLOCKED, m.move("q", DOWN).result());
        assertEquals(ALREADY_MOVING, m.move("p", UP).result());
        assertEquals(RIGHT, m.process("p").direction());
        m.advanceToNextCompletion(.2);
        assertEquals(ENTITY_BLOCKED, m.move("n", LEFT).result());
        assertEquals(ACCEPTED, m.move("q", DOWN).result());
        assertThrows(UnsupportedOperationException.class, () -> m.reservations().clear());
    }

    @Test void speedChangesApplyOnlyToNewMovesAndActorsShareTimeline() {
        var m = grid(Map.of("p", tile(1, 1), "n", tile(3, 3)));
        m.setConfig(MovementConfig.SLOW);
        assertEquals(ACCEPTED, m.move("p", UP).result());
        m.setConfig(MovementConfig.NORMAL);
        assertEquals(ACCEPTED, m.move("n", LEFT).result());
        var first = m.advanceToNextCompletion(.5);
        assertEquals("n", first.completions().getFirst().entityId());
        assertEquals(.3, first.remainingSeconds(), 1e-12);
        assertEquals(2.0, m.process("p").durationSeconds());
        assertEquals(.1, m.process("p").progress(), 1e-12);
        m.advanceToNextCompletion(first.remainingSeconds());
        assertEquals(.25, m.process("p").progress(), 1e-12);
        assertEquals(new GroundAnchor(48, 56), m.renderAnchor("p"));
        assertEquals(SUCCESS, m.advanceToNextCompletion(1.5).completions().getFirst().result());
        assertEquals(ACCEPTED, m.move("p", UP).result());
        assertEquals(.2, m.process("p").durationSeconds());
    }

    @Test void simultaneousArrivalsAreUniqueAndStable() {
        var m = grid(Map.of("z", tile(1, 1), "a", tile(3, 3)));
        m.move("z", RIGHT);
        m.move("a", UP);
        var result = m.advanceToNextCompletion(.2);
        assertEquals(java.util.List.of("a", "z"),
            result.completions().stream().map(GridMovement.Attempt::entityId).toList());
        assertTrue(m.reservations().isEmpty());
        assertTrue(m.advanceToNextCompletion(1).completions().isEmpty());
    }

    @Test void invalidTimeRejectedWithoutChangingState() {
        var m = grid(Map.of("p", tile(1, 1)));
        m.move("p", RIGHT);
        assertThrows(IllegalArgumentException.class, () -> m.advanceToNextCompletion(-1));
        assertThrows(IllegalArgumentException.class, () -> m.advanceToNextCompletion(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new MovementConfig(0));
        assertEquals(0, m.process("p").elapsedSeconds(), 0);
        assertTrue(m.advanceToNextCompletion(0).completions().isEmpty());
    }
}
