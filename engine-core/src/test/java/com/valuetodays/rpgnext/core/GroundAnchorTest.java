package com.valuetodays.rpgnext.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GroundAnchorTest {
    @Test void tileCenterAndOneTileMovement() {
        var map = new TileMap(80,60,32);
        var anchor = GroundAnchor.atTile(map,10,10);
        assertEquals(new GroundAnchor(336,336),anchor);
        assertEquals(new GroundAnchor(368,336),GroundAnchor.atTile(map,11,10));
        assertEquals(new GroundAnchor(336,368),GroundAnchor.atTile(map,10,11));
    }

    @Test void invalidPositionsRejected() {
        var map = new TileMap(12,8,32);
        assertThrows(IllegalArgumentException.class, () -> GroundAnchor.atTile(map,-1,0));
        assertThrows(IllegalArgumentException.class, () -> GroundAnchor.atTile(map,12,0));
        assertThrows(IllegalArgumentException.class, () -> new GroundAnchor(Float.NaN,0));
        assertThrows(IllegalArgumentException.class, () -> new GroundAnchor(0,Float.POSITIVE_INFINITY));
        assertEquals(new GroundAnchor(0,0),new GroundAnchor(-0f,-0f));
    }
}
