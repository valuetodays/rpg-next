package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import org.junit.jupiter.api.Test;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class EventFixturesTest {
    @Test void fixturesValidateAndRegionTilesAreReachableExceptIntentionalWall() {
        var fixtures = new EventFixtures();
        for (var map : fixtures.catalog().maps().values()) {
            var seen = new HashSet<TilePosition>();
            var queue = new ArrayDeque<TilePosition>();
            queue.add(map.defaultSpawn());
            seen.add(map.defaultSpawn());
            while (!queue.isEmpty()) {
                var p = queue.removeFirst();
                for (var n : List.of(new TilePosition(p.x() - 1, p.y()), new TilePosition(p.x() + 1, p.y()),
                    new TilePosition(p.x(), p.y() - 1), new TilePosition(p.x(), p.y() + 1))) {
                    if (map.collision().isWalkable(n) && !map.npcSpawns().containsValue(n) && seen.add(n)) {
                        queue.addLast(n);
                    }
                }
            }
            for (var region : map.regions().values()) {
                if (region.id().equals("wall")) {
                    assertTrue(region.tiles().stream().noneMatch(map.collision()::isWalkable));
                } else {
                    assertTrue(seen.containsAll(region.tiles()), map.id() + "/" + region.id());
                }
            }
            assertEquals(fixtures.visual(map.id()).npcSpawns(), map.npcSpawns());
        }
    }

    @Test void timerFixtureRunsWithoutMovementLock() {
        var f = new EventFixtures();
        var r = new RuntimeCoordinator(f.catalog(), EventFixtures.LARGE);
        for (int i = 0; i < 3; i++) {
            r.advanceFrame(.2, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        }
        assertEquals("timer", r.activeEvent().eventId());
        assertFalse(r.locked("player"));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        assertEquals(new TilePosition(10, 14), r.movement().position("player"));
        assertEquals("timer", r.activeEvent().eventId());
        r.advanceFrame(1.3, RuntimeCoordinator.Input.NONE);
        assertNull(r.activeEvent());
        assertTrue(r.history().stream().anyMatch(t -> "Timer finished".equals(t.detail())));
    }

    @Test void smallMapReservationConflictPreservedThroughActualCoordinator() {
        var f = new EventFixtures();
        for (boolean npcFirst : List.of(true, false)) {
            var r = new RuntimeCoordinator(f.catalog(), EventFixtures.SMALL);
            r.advanceFrame(.2, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
            r.setConfig(com.valuetodays.rpgnext.core.MovementConfig.SLOW);
            var npc = new RuntimeCoordinator.Input(null, null, false, false,
                List.of(new RuntimeCoordinator.MoveInput("npc-0", UP)));
            var player = new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of());
            r.advanceFrame(.1, npcFirst ? npc : player);
            r.advanceFrame(.1, npcFirst ? player : npc);
            String loser = npcFirst ? "player" : "npc-0";
            String winner = npcFirst ? "npc-0" : "player";
            assertEquals(com.valuetodays.rpgnext.core.MovementResult.RESERVED_BLOCKED,
                r.lastRequest(loser).result());
            assertEquals(winner, r.lastRequest(loser).blockingEntity());
            r.advanceFrame(2, RuntimeCoordinator.Input.NONE);
            assertEquals(winner, r.movement().occupantAt(new TilePosition(7, 5)));
            assertTrue(r.movement().reservations().isEmpty());
            assertEquals(EventFixtures.SMALL, r.map().id());
        }
    }

    @Test void actualFixturePortalRoundTripAndDiagnosticReset() {
        var f = new EventFixtures();
        var r = new RuntimeCoordinator(f.catalog(), EventFixtures.LARGE);
        // Reach (7,13) without entering any blocking event region.
        for (int i = 0; i < 3; i++) {
            r.advanceFrame(.2, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        }
        for (int i = 0; i < 3; i++) {
            r.advanceFrame(.2, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        }
        assertEquals(EventFixtures.SMALL, r.map().id());
        assertEquals(new TilePosition(3, 7), r.movement().position("player"));
        assertTrue(r.history().isEmpty());
        r.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        r.advanceFrame(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        r.advanceFrame(.2, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        assertEquals(EventFixtures.LARGE, r.map().id());
        assertEquals(new TilePosition(7, 13), r.movement().position("player"));
        r.resetMap(EventFixtures.SMALL, new TilePosition(6, 4));
        assertEquals(new TilePosition(6, 4), r.movement().position("player"));
        assertTrue(r.history().isEmpty());
    }
}
