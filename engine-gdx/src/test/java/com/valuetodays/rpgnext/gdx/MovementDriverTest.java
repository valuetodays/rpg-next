package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.*;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.MovementResult.*;

class MovementDriverTest {
    private static TilePosition tile(int x, int y) {
        return new TilePosition(x, y);
    }

    private static GridMovement grid(Set<TilePosition> blocked) {
        return new GridMovement(new CollisionMap(new TileMap(30, 10, 32), blocked),
            Map.of("player", tile(1, 1)));
    }

    @Test void latestTapBufferedReverseAndReleaseStops() {
        var m = grid(Set.of());
        var d = new MovementDriver(m);
        d.playerInput(RIGHT, null);
        d.advanceFrame(.05, null);
        d.playerInput(UP, null);
        d.playerInput(LEFT, null);
        assertEquals(LEFT, d.buffered());
        d.advanceFrame(.2, null);
        assertNull(d.buffered());
        assertEquals(tile(2, 1), m.position("player"));
        assertEquals(LEFT, m.process("player").direction());
        assertEquals(.05, m.process("player").elapsedSeconds(), 1e-12);
        assertEquals(SUCCESS, d.lastCompletion("player").result());
        d.advanceFrame(.3, null);
        assertEquals(tile(1, 1), m.position("player"));
        assertEquals(MovementState.IDLE, m.state("player"));
        var completion = d.lastCompletion("player");
        d.advanceFrame(1, null);
        assertSame(completion, d.lastCompletion("player"));
    }

    @Test void heldDirectionUsesRemainingTimeAndCannotCrossObstacle() {
        var m = grid(Set.of(tile(4, 1)));
        var d = new MovementDriver(m);
        d.playerInput(RIGHT, RIGHT);
        d.advanceFrame(2, RIGHT);
        assertEquals(tile(3, 1), m.position("player"));
        assertEquals(STATIC_BLOCKED, d.lastRequest("player").result());
        assertEquals(SUCCESS, d.lastCompletion("player").result());
        assertEquals(MovementState.IDLE, m.state("player"));
        assertTrue(m.reservations().isEmpty());
    }

    @Test void sameElapsedTimeAtMultipleFrameRates() {
        for (int fps : new int[]{15, 30, 60, 144, 240}) {
            var m = grid(Set.of());
            var d = new MovementDriver(m);
            // 1.1 s: five completed tiles, halfway through the sixth.
            double remaining = 1.1;
            while (remaining > 1e-12) {
                double dt = Math.min(remaining, 1.0 / fps);
                d.playerInput(null, RIGHT);
                d.advanceFrame(dt, RIGHT);
                remaining -= dt;
            }
            assertEquals(tile(6, 1), m.position("player"), "FPS " + fps);
            assertEquals(.5, m.process("player").progress(), 1e-9, "FPS " + fps);
            assertEquals(224f, m.renderAnchor("player").x(), 1e-4f);
            d.playerInput(null, null);
            d.advanceFrame(.25, null);
            assertEquals(tile(7, 1), m.position("player"));
            assertEquals(MovementState.IDLE, m.state("player"));
        }
    }

    @Test void npcAnchorChangesBeforeLogicalTileAndSortUsesIt() {
        var map = ExperimentMap.large();
        var m = map.movementAt(10, 10);
        var d = new MovementDriver(m);
        var npc = map.entities(false).stream().filter(e -> e.id().equals("npc-0"))
            .findFirst().orElseThrow();
        d.request("npc-0", UP);
        d.advanceFrame(.1, null);
        assertEquals(tile(11, 10), m.position("npc-0"));
        var halfway = map.runtimeEntity(npc, m);
        assertEquals(new GroundAnchor(368, 352), halfway.anchor());
        var other = new RenderEntity("player", new GroundAnchor(336, 344), npc.parts());
        assertTrue(RenderEntity.DRAW_ORDER.compare(npc, other) > 0);
        assertTrue(RenderEntity.DRAW_ORDER.compare(halfway, other) < 0);
        var tie = new RenderEntity("player", new GroundAnchor(336, 352), npc.parts());
        assertTrue(RenderEntity.DRAW_ORDER.compare(halfway, tie) < 0);
        assertEquals(ALREADY_MOVING, d.request("npc-0", DOWN).result());
        d.advanceFrame(.1, null);
        assertEquals(SUCCESS, d.lastCompletion("npc-0").result());
        assertEquals(tile(11, 11), m.position("npc-0"));
    }

    @Test void newMapDriverHasNoOldProcessesOrInput() {
        var map = ExperimentMap.large();
        var m = map.movementAt(10, 10);
        var d = new MovementDriver(m);
        d.playerInput(LEFT, LEFT);
        d.playerInput(UP, UP);
        assertNotNull(d.buffered());
        assertFalse(m.reservations().isEmpty());
        var small = ExperimentMap.small();
        var next = small.movementAt(6, 4);
        var nextDriver = new MovementDriver(next);
        assertNull(nextDriver.buffered());
        assertNull(nextDriver.lastRequest("player"));
        assertNull(nextDriver.lastCompletion("player"));
        assertEquals(MovementState.IDLE, next.state("player"));
        assertTrue(next.reservations().isEmpty());
        assertEquals(tile(6, 4), next.position("player"));
    }
}
