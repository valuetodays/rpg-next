package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GroundAnchor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RenderEntityTest {
    private static RenderEntity entity(String id,float y,float height) {
        return new RenderEntity(id,new GroundAnchor(100,y),
            List.of(new RenderEntity.Part(-16,0,32,height,1,1,1)));
    }

    @Test void fartherGroundYDrawnFirstAndTiesUseId() {
        var a=entity("a",100,64);
        var b=entity("b",100,128);
        var c=entity("c",132,32);
        var d=entity("d",68,256);
        var order=new ArrayList<>(List.of(d,b,c,a));
        order.sort(RenderEntity.DRAW_ORDER);
        assertEquals(List.of(c,a,b,d),order);
        Collections.reverse(order);
        order.sort(RenderEntity.DRAW_ORDER);
        assertEquals(List.of(c,a,b,d),order);
    }

    @Test void visualHeightDoesNotChangeSortKey() {
        var player=entity("player",132,64);
        var tree=entity("tree",100,128);
        var shortTree=entity("tree",100,96);
        assertTrue(RenderEntity.DRAW_ORDER.compare(player,tree)<0);
        assertEquals(RenderEntity.DRAW_ORDER.compare(player,tree),
                     RenderEntity.DRAW_ORDER.compare(player,shortTree));
        assertEquals(0,RenderEntity.DRAW_ORDER.compare(tree,shortTree));
        assertEquals(tree.anchor(),shortTree.anchor());
        assertEquals(128f,tree.bounds().height());
        assertEquals(96f,shortTree.bounds().height());
    }

    @Test void boundsUseAnchorAndAllParts() {
        var tree=new RenderEntity("tree",new GroundAnchor(336,336),List.of(
            new RenderEntity.Part(-8,0,16,96,1,1,1),
            new RenderEntity.Part(-48,64,96,64,1,1,1)));
        assertEquals(new RenderEntity.Bounds(288,336,96,128),tree.bounds());
        assertThrows(UnsupportedOperationException.class,()->tree.parts().clear());
    }

    @Test void movingAcrossAnchorReversesOrder() {
        var tree=entity("tree",336,128);
        assertTrue(RenderEntity.DRAW_ORDER.compare(entity("player",368,64),tree)<0);
        assertTrue(RenderEntity.DRAW_ORDER.compare(entity("player",304,64),tree)>0);
        assertTrue(RenderEntity.DRAW_ORDER.compare(entity("player",336,64),tree)<0);
    }
}
