package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.GridMovement;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Immutable experiment fixtures: presentation and independent logical collision data. */
record ExperimentMap(TileMap grid, int spawnX, int spawnY, List<VisualRect> rectangles,
                     List<RenderEntity> normalEntities, List<RenderEntity> shortEntities,
                     CollisionMap collision, Map<String, TilePosition> npcSpawns) {
    enum Layer { GROUND, DECORATION, ENTITIES, FOREGROUND }
    record VisualRect(Layer layer, float x, float y, float width, float height,
                      float red, float green, float blue) {}

    ExperimentMap {
        if (!grid.contains(spawnX, spawnY) || !grid.equals(collision.grid())) {
            throw new IllegalArgumentException("Invalid spawn or collision geometry");
        }
        npcSpawns = Map.copyOf(npcSpawns);
        rectangles = List.copyOf(rectangles);
        normalEntities = List.copyOf(normalEntities);
        shortEntities = List.copyOf(shortEntities);
        if (normalEntities.size()!=shortEntities.size()) {
            throw new IllegalArgumentException("Variant mismatch");
        }
        var ids = new HashSet<String>();
        ids.add("player");
        for (int i=0;i<normalEntities.size();i++) {
            var normal=normalEntities.get(i);
            var shorter=shortEntities.get(i);
            if (!ids.add(normal.id()) || !normal.id().equals(shorter.id()) || !normal.anchor().equals(shorter.anchor())) {
                throw new IllegalArgumentException("Duplicate ID or inconsistent variant anchor");
            }
        }
        if (rectangles.stream().anyMatch(r -> r.layer()==Layer.ENTITIES)) {
            throw new IllegalArgumentException("Entities must be grouped by ground anchor");
        }
        if (!ids.containsAll(npcSpawns.keySet()) || npcSpawns.containsKey("player")) {
            throw new IllegalArgumentException("Invalid NPC IDs");
        }
    }

    List<RenderEntity> entities(boolean shorter) { return shorter?shortEntities:normalEntities; }
    GridMovement movementAt(int x, int y) {
        var initial = new HashMap<>(npcSpawns);
        initial.put("player", new TilePosition(x, y));
        return new GridMovement(collision, initial);
    }

    RenderEntity runtimeEntity(RenderEntity entity, GridMovement movement) {
        if (!npcSpawns.containsKey(entity.id())) {
            return entity;
        }
        var tile = movement.position(entity.id());
        return new RenderEntity(entity.id(), GroundAnchor.atTile(grid,tile.x(),tile.y()),entity.parts());
    }

    static ExperimentMap large() { return create(80,60,10,10); }
    static ExperimentMap small() { return create(12,8,6,4); }

    private static ExperimentMap create(int cols, int rows, int spawnX, int spawnY) {
        var grid = new TileMap(cols, rows, 32);
        var rects = new ArrayList<VisualRect>();
        var normal = new ArrayList<RenderEntity>();
        var shorter = new ArrayList<RenderEntity>();
        for (int j=5; j<rows; j+=10) for (int i=5; i<cols; i+=10)
            add(rects,grid,Layer.DECORATION,i+.125f,j+.125f,.75f,.75f,.8f,.38f,.16f);
        for (int j=8; j<rows; j+=10) for (int i=8; i<cols; i+=10)
            add(rects,grid,Layer.DECORATION,i+.125f,j+.125f,.75f,.75f,.28f,.48f,.9f);

        var blocked = new HashSet<TilePosition>();
        var npcs = new HashMap<String, TilePosition>();
        fixture(rects,normal,shorter,grid,spawnX,spawnY,"0");
        collisionFixture(rects, grid, blocked, npcs, spawnX, spawnY, "0");
        if (cols/2!=spawnX || rows/2!=spawnY) {
            fixture(rects,normal,shorter,grid,cols/2,rows/2,"1");
            collisionFixture(rects, grid, blocked, npcs, cols/2, rows/2, "1");
        }
        return new ExperimentMap(grid,spawnX,spawnY,rects,normal,shorter,
            new CollisionMap(grid, blocked), npcs);
    }

    private static void fixture(List<VisualRect> r,List<RenderEntity> normal,List<RenderEntity> shorter,
                                TileMap g,int x,int y,String suffix) {
        add(r,g,Layer.DECORATION,x-3,y,7,1,.69f,.57f,.36f);
        add(r,g,Layer.DECORATION,x-1,y-2,1,4,.69f,.57f,.36f);

        var root=GroundAnchor.atTile(g,x-2,y-1);
        normal.add(tree("tree-"+suffix,root,128));
        shorter.add(tree("tree-"+suffix,root,96));
        var npc=new RenderEntity("npc-"+suffix,GroundAnchor.atTile(g,x+1,y),
            List.of(new RenderEntity.Part(-16,0,32,64,.85f,.43f,.18f)));
        var house=new RenderEntity("house-"+suffix,GroundAnchor.atTile(g,x+3,y-1),
            List.of(new RenderEntity.Part(-64,0,128,96,.64f,.46f,.30f)));
        normal.add(npc); normal.add(house);
        shorter.add(npc); shorter.add(house);

        // Remains a separate, intentionally overlapping foreground test strip.
        add(r,g,Layer.FOREGROUND,x+.35f,y+1.3f,3.65f,.45f,.52f,.32f,.74f);
    }

    private static void collisionFixture(List<VisualRect> r, TileMap g, Set<TilePosition> blocked,
                                         Map<String, TilePosition> npcs, int x, int y, String suffix) {
        blocked.add(new TilePosition(x-2,y-1));
        for (int bx=x+2; bx<=x+4; bx++) {
            for (int by=y-1; by<=y; by++) {
                blocked.add(new TilePosition(bx,by));
            }
        }
        for (int bx=x; bx<=x+2; bx++) {
            blocked.add(new TilePosition(bx,y-3));
            add(r,g,Layer.DECORATION,bx,y-3,1,1,.48f,.49f,.52f);
        }
        npcs.put("npc-"+suffix,new TilePosition(x+1,y));
    }

    private static RenderEntity tree(String id, GroundAnchor root, int height) {
        return new RenderEntity(id,root,List.of(
            new RenderEntity.Part(-8,0,16,height*.75f,.48f,.29f,.14f),
            new RenderEntity.Part(-48,height*.5f,96,height*.5f,.22f,.53f,.27f)
        ));
    }

    private static void add(List<VisualRect> r,TileMap g,Layer layer,
                            float x,float y,float width,float height,float red,float green,float blue) {
        int t=g.tileSize();
        r.add(new VisualRect(layer,x*t,y*t,width*t,height*t,red,green,blue));
    }
}
