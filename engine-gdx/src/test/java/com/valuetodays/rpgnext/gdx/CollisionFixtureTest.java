package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.TilePosition;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.MovementResult.*;
import static org.junit.jupiter.api.Assertions.*;

class CollisionFixtureTest {
    private TilePosition tile(int x,int y) {
        return new TilePosition(x,y);
    }

    @Test void fixturesHaveIndependentStaticAndDynamicCells() {
        for (var map : new ExperimentMap[]{ExperimentMap.large(),ExperimentMap.small()}) {
            assertEquals(map.npcSpawns().size()*10,map.collision().blocked().size());
            for (var npc : map.npcSpawns().entrySet()) {
                int x=npc.getValue().x()-1,y=npc.getValue().y();
                var move=map.movementAt(x,y);
                assertEquals(ENTITY_BLOCKED,move.move("player",RIGHT).result());
                assertFalse(map.collision().isWalkable(tile(x-2,y-1)));
                assertTrue(map.collision().isWalkable(tile(x-2,y)));
                assertTrue(map.collision().isWalkable(tile(x-2,y-2)));
                for (int bx=x+2;bx<=x+4;bx++) {
                    for (int by=y-1;by<=y;by++) {
                        assertFalse(map.collision().isWalkable(tile(bx,by)));
                    }
                }
                for (int bx=x;bx<=x+2;bx++) {
                    assertFalse(map.collision().isWalkable(tile(bx,y-3)));
                }
                assertTrue(map.collision().isWalkable(tile(x+1,y+1)));
                assertEquals(ACCEPTED,move.move(npc.getKey(),UP).result());
                assertEquals(SUCCESS,move.advanceToNextCompletion(.2).completions().getFirst().result());
                assertEquals(ACCEPTED,move.move("player",RIGHT).result());
                assertEquals(SUCCESS,move.advanceToNextCompletion(.2).completions().getFirst().result());
                assertEquals(ENTITY_BLOCKED,move.move(npc.getKey(),DOWN).result());
                assertEquals("player",move.occupantAt(tile(x+1,y)));
                for (boolean shorter : new boolean[]{false,true}) {
                    var definition=map.entities(shorter).stream()
                        .filter(e->e.id().equals(npc.getKey())).findFirst().orElseThrow();
                    var runtime=map.runtimeEntity(definition,move);
                    assertEquals(GroundAnchor.atTile(map.grid(),x+1,y+1),runtime.anchor());
                    assertEquals(definition.parts(),runtime.parts());
                }
                assertEquals(npc.getValue(),map.movementAt(x,y).position(npc.getKey()));
            }
        }
    }
}
