package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GroundAnchor;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.valuetodays.rpgnext.gdx.ExperimentMap.Layer;

class ExperimentMapTest {
    @Test void fixturesAreInBoundsAndImmutable() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(), ExperimentMap.small()}) {
            assertTrue(map.grid().contains(map.spawnX(),map.spawnY()));
            for (var r : map.rectangles()) {
                assertInBounds(map,r.x(),r.y(),r.width(),r.height());
                assertNotEquals(Layer.ENTITIES,r.layer());
            }
            for (boolean shorter : new boolean[]{false,true}) {
                var ids=new HashSet<String>();
                for (var e:map.entities(shorter)) {
                    assertTrue(ids.add(e.id()));
                    assertNotEquals("player",e.id());
                    var b=e.bounds();
                    assertInBounds(map,b.x(),b.y(),b.width(),b.height());
                    assertEquals(e.id().startsWith("tree")?(shorter?96f:128f):
                        e.id().startsWith("npc")?64f:96f,b.height());
                }
                assertThrows(UnsupportedOperationException.class,()->map.entities(shorter).clear());
            }
            assertThrows(UnsupportedOperationException.class,()->map.rectangles().clear());
        }
    }

    @Test void eachSpawnHasIntentionalDecorationAndForegroundOverlap() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(),ExperimentMap.small()}) {
            int[][] spawns={{map.spawnX(),map.spawnY()},{map.grid().columns()/2,map.grid().rows()/2}};
            for (int[] spawn:spawns) {
                var a=GroundAnchor.atTile(map.grid(),spawn[0],spawn[1]);
                assertTrue(map.rectangles().stream().anyMatch(r->r.layer()==Layer.DECORATION &&
                    overlap(r.x(),r.y(),r.width(),r.height(),a.x()-16,a.y(),32,64)));
                assertTrue(map.rectangles().stream().anyMatch(r->r.layer()==Layer.FOREGROUND &&
                    overlap(r.x(),r.y(),r.width(),r.height(),a.x()-16,a.y(),32,64)));
            }
        }
    }

    @Test void treeNpcAndHouseHaveReachableFrontAndBackOverlap() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(),ExperimentMap.small()}) {
            for (boolean shorter : new boolean[]{false,true}) {
                for (var entity:map.entities(shorter)) {
                    float x=entity.anchor().x(), y=entity.anchor().y();
                    for (int dy:new int[]{-32,32}) {
                        assertTrue(map.grid().contains((int)(x/32),(int)((y+dy)/32)));
                        assertTrue(entity.parts().stream().anyMatch(p->overlap(
                            x+p.x(),y+p.y(),p.width(),p.height(),x-16,y+dy,32,64)),entity.id()+" dy="+dy);
                    }
                }
            }
        }
    }

    @Test void variantsKeepIdsAndAnchors() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(),ExperimentMap.small()}) {
            for (int i=0;i<map.entities(false).size();i++) {
                var a=map.entities(false).get(i);
                var b=map.entities(true).get(i);
                assertEquals(a.id(),b.id());
                assertEquals(a.anchor(),b.anchor());
                assertEquals(0,RenderEntity.DRAW_ORDER.compare(a,b));
            }
        }
    }

    private static void assertInBounds(ExperimentMap map,float x,float y,float w,float h) {
        assertTrue(x>=0 && y>=0 && w>0 && h>0);
        assertTrue(x+w<=map.grid().worldWidth());
        assertTrue(y+h<=map.grid().worldHeight());
    }

    private static boolean overlap(float ax,float ay,float aw,float ah,float x,float y,float w,float h) {
        return ax<x+w && ax+aw>x && ay<y+h && ay+ah>y;
    }
}
