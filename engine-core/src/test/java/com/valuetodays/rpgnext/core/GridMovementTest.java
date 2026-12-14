package com.valuetodays.rpgnext.core;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.MovementResult.*;

class GridMovementTest {
    private static TilePosition tile(int x, int y) {
        return new TilePosition(x,y);
    }

    @Test void eachBoundaryRejectsWithoutMoving() {
        var map = new CollisionMap(new TileMap(3,3,32),Set.of());
        var corners = Map.of(LEFT,tile(0,1),RIGHT,tile(2,1),UP,tile(1,2),DOWN,tile(1,0));
        for (var entry : corners.entrySet()) {
            var move = new GridMovement(map,Map.of("player",entry.getValue()));
            assertEquals(OUT_OF_BOUNDS,move.move("player",entry.getKey()).result());
            assertEquals(entry.getValue(),move.position("player"));
            assertEquals("player",move.occupantAt(entry.getValue()));
        }
    }

    @Test void eachStaticCellBlocks() {
        var blocked = Set.of(tile(2,1),tile(3,1),tile(4,1),tile(2,2),tile(3,2),tile(4,2));
        var map = new CollisionMap(new TileMap(7,5,32),blocked);
        for (int x=2;x<=4;x++) {
            for (int y=1;y<=2;y++) {
                var from = tile(x,y==1?0:3);
                var move = new GridMovement(map,Map.of("player",from));
                var attempt = move.move("player",y==1?UP:DOWN);
                assertEquals(STATIC_BLOCKED,attempt.result());
                assertEquals(tile(x,y),attempt.target());
                assertEquals(from,move.position("player"));
            }
        }
        assertThrows(UnsupportedOperationException.class,()->map.blocked().clear());
    }

    @Test void bothActorsBlockAndReleaseOccupancy() {
        var map = new CollisionMap(new TileMap(5,5,32),Set.of());
        var move = new GridMovement(map,Map.of("player",tile(1,1),"npc",tile(2,1)));
        var hit = move.move("player",RIGHT);
        assertEquals(ENTITY_BLOCKED,hit.result());
        assertEquals("npc",hit.blockingEntity());
        assertEquals(tile(1,1),move.position("player"));
        assertEquals(ACCEPTED,move.move("npc",UP).result());
        assertEquals(SUCCESS,move.advanceToNextCompletion(.2).completions().getFirst().result());
        assertNull(move.occupantAt(tile(2,1)));
        assertEquals(ACCEPTED,move.move("player",RIGHT).result());
        assertEquals(SUCCESS,move.advanceToNextCompletion(.2).completions().getFirst().result());
        assertEquals("player",move.occupantAt(tile(2,1)));
        assertNull(move.occupantAt(tile(1,1)));
        hit = move.move("npc",DOWN);
        assertEquals(ENTITY_BLOCKED,hit.result());
        assertEquals("player",hit.blockingEntity());
        assertEquals(tile(2,2),move.position("npc"));
        assertEquals(ENTITY_BLOCKED,move.move("player",UP).result());
        assertThrows(UnsupportedOperationException.class,()->move.positions().clear());
    }

    @Test void invalidInitialStateRejected() {
        var map = new CollisionMap(new TileMap(3,3,32),Set.of(tile(1,1)));
        assertThrows(IllegalArgumentException.class,()->new GridMovement(map,Map.of("p",tile(1,1))));
        assertThrows(IllegalArgumentException.class,()->new GridMovement(map,Map.of("p",tile(3,0))));
        assertThrows(IllegalArgumentException.class,()->new GridMovement(map,Map.of("p",tile(0,0),"n",tile(0,0))));
        assertThrows(IllegalArgumentException.class,()->new CollisionMap(map.grid(),Set.of(tile(-1,0))));
    }
}
