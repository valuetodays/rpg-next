package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.*;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.RIGHT;
import static com.valuetodays.rpgnext.core.MovementResult.SUCCESS;

class MovementTimingTest {
    @Test void normalAndSlowAcrossFrameSchedules() {
        for (var config : new MovementConfig[]{MovementConfig.NORMAL, MovementConfig.SLOW}) {
            String mode = config.equals(MovementConfig.NORMAL) ? "NORMAL" : "SLOW";
            for (int fps : new int[]{15, 30, 60, 144, 240}) {
                verify(mode, config, fps + "FPS", new double[]{1.0 / fps});
            }
            verify(mode, config, "IRREGULAR", new double[]{.007, .113, .019, .37, .004});
            verify(mode, config, "SINGLE_DELTA", new double[]{config.secondsPerTile() * 5.5});
        }
    }

    private static void verify(String mode, MovementConfig config, String schedule, double[] deltas) {
        var source = new TilePosition(6, 1);
        var target = new TilePosition(7, 1);
        var m = new GridMovement(new CollisionMap(new TileMap(30, 10, 32), Set.of()),
            Map.of("player", new TilePosition(1, 1)));
        m.setConfig(config);
        var driver = new MovementDriver(m);
        double duration = config.secondsPerTile();
        double remaining = duration * 5.5;
        double elapsed = 0;
        int frames = 0;
        String label = mode + "/" + schedule;
        while (remaining > 1e-12) {
            double dt = Math.min(remaining, deltas[frames % deltas.length]);
            driver.playerInput(null, RIGHT);
            driver.advanceFrame(dt, RIGHT);
            elapsed += dt;
            remaining -= dt;
            frames++;
        }

        assertEquals(duration * 5.5, elapsed, 1e-10, label);
        assertEquals(source, m.position("player"), label);
        assertEquals(MovementState.MOVING, m.state("player"), label);
        assertEquals(target, m.process("player").target(), label);
        assertEquals(.5, m.process("player").progress(), 1e-9, label);
        assertEquals(duration * .5, m.process("player").elapsedSeconds(), 1e-9, label);
        assertEquals(224f, m.renderAnchor("player").x(), 1e-4f, label);
        assertEquals(48f, m.renderAnchor("player").y(), 1e-4f, label);
        assertEquals("player", m.occupantAt(source), label);
        assertNull(m.occupantAt(target), label);
        assertEquals(Map.of(target, "player"), m.reservations(), label);
        double progress = m.process("player").progress();
        var anchor = m.renderAnchor("player");

        driver.playerInput(null, null);
        driver.advanceFrame(duration * .5 + .01, null);
        assertEquals(target, m.position("player"), label);
        assertEquals(new GroundAnchor(240, 48), m.renderAnchor("player"), label);
        assertEquals(MovementState.IDLE, m.state("player"), label);
        assertNull(m.process("player"), label);
        assertNull(m.occupantAt(source), label);
        assertEquals("player", m.occupantAt(target), label);
        assertTrue(m.reservations().isEmpty(), label);
        var completion = driver.lastCompletion("player");
        assertNotNull(completion, label);
        assertEquals(SUCCESS, completion.result(), label);
        assertEquals(target, completion.target(), label);
        driver.advanceFrame(duration * 2, null);
        assertSame(completion, driver.lastCompletion("player"), label);
        assertEquals(target, m.position("player"), label);

        System.out.printf(Locale.ROOT,
            "TIMING %s %s frames=%d elapsed=%.9f logical=(6,1) target=(7,1) progress=%.9f anchor=(%.4f,%.4f) released=(7,1) IDLE PASS%n",
            mode, schedule, frames, elapsed, progress, anchor.x(), anchor.y());
    }
}
