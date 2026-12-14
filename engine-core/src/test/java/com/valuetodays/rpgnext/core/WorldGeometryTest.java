package com.valuetodays.rpgnext.core;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WorldGeometryTest {
    @Test void tiles() {
        assertEquals(-1, WorldGeometry.tile(-0.1f,32));
        assertEquals(0, WorldGeometry.tile(31.99f,32));
        assertEquals(1, WorldGeometry.tile(32,32));
        assertEquals(48f, WorldGeometry.center(1,32));
    }
    @Test void cameraBounds() {
        assertEquals(320f, WorldGeometry.camera(0,2560,640));
        assertEquals(2240f, WorldGeometry.camera(2560,2560,640));
        assertEquals(1000f, WorldGeometry.camera(1000,2560,640));
        assertEquals(192f, WorldGeometry.camera(0,384,640));
    }
}
