package com.valuetodays.rpgnext.gdx;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.valuetodays.rpgnext.gdx.ExperimentMap.Layer;

class ExperimentMapTest {
    @Test void fixturesAreInBoundsAndImmutable() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(), ExperimentMap.small()}) {
            assertTrue(map.grid().contains(map.spawnX(), map.spawnY()));
            for (var r : map.rectangles()) {
                assertTrue(r.x() >= 0 && r.y() >= 0);
                assertTrue(r.width() > 0 && r.height() > 0);
                assertTrue(r.x()+r.width() <= map.grid().worldWidth());
                assertTrue(r.y()+r.height() <= map.grid().worldHeight());
            }
            assertThrows(UnsupportedOperationException.class, () -> map.rectangles().clear());
        }
    }

    @Test void eachSpawnHasIntentionalDecorationAndForegroundOverlap() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(), ExperimentMap.small()}) {
            int[][] spawns={{map.spawnX(),map.spawnY()},{map.grid().columns()/2,map.grid().rows()/2}};
            for (int[] spawn : spawns) {
                float x=(spawn[0]+.5f)*map.grid().tileSize(), y=(spawn[1]+.5f)*map.grid().tileSize();
                assertTrue(map.rectangles().stream().anyMatch(r -> r.layer()==Layer.DECORATION
                    && overlaps(r,x-10,y-10,20,20)));
                assertTrue(map.rectangles().stream().anyMatch(r -> r.layer()==Layer.FOREGROUND
                    && overlaps(r,x-10,y-10,20,20)));
                assertTrue(map.rectangles().stream().anyMatch(r -> r.layer()==Layer.ENTITIES
                    && overlaps(r,x+32-10,y-10,20,20)));
            }
        }
    }

    private static boolean overlaps(ExperimentMap.VisualRect r,float x,float y,float w,float h) {
        return r.x() < x+w && r.x()+r.width() > x && r.y() < y+h && r.y()+r.height() > y;
    }
}
