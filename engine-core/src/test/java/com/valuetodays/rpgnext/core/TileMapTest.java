package com.valuetodays.rpgnext.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TileMapTest {
    @Test void largeAndSmallDimensions() {
        var large = new TileMap(80, 60, 32);
        assertEquals(2560, large.worldWidth());
        assertEquals(1920, large.worldHeight());
        var small = new TileMap(12, 8, 32);
        assertEquals(384, small.worldWidth());
        assertEquals(256, small.worldHeight());
    }

    @Test void boundsAreHalfOpen() {
        var map = new TileMap(12, 8, 32);
        assertTrue(map.contains(0, 0));
        assertTrue(map.contains(11, 7));
        assertFalse(map.contains(-1, 0));
        assertFalse(map.contains(0, -1));
        assertFalse(map.contains(12, 0));
        assertFalse(map.contains(0, 8));
    }

    @Test void invalidDimensionsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TileMap(0, 8, 32));
        assertThrows(IllegalArgumentException.class, () -> new TileMap(12, -1, 32));
        assertThrows(IllegalArgumentException.class, () -> new TileMap(12, 8, 0));
        assertThrows(ArithmeticException.class, () -> new TileMap(Integer.MAX_VALUE, 8, 32));
    }
}
