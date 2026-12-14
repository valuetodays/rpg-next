package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TileMap;
import java.util.ArrayList;
import java.util.List;

/** V03.01 presentation fixtures. No collision or event semantics. */
record ExperimentMap(TileMap grid, int spawnX, int spawnY, List<VisualRect> rectangles) {
    enum Layer { GROUND, DECORATION, ENTITIES, FOREGROUND }
    record VisualRect(Layer layer, float x, float y, float width, float height,
                      float red, float green, float blue) {}

    ExperimentMap {
        if (!grid.contains(spawnX, spawnY)) throw new IllegalArgumentException("Invalid spawn");
        rectangles = List.copyOf(rectangles);
    }

    static ExperimentMap large() { return create(80, 60, 10, 10); }
    static ExperimentMap small() { return create(12, 8, 6, 4); }

    private static ExperimentMap create(int cols, int rows, int spawnX, int spawnY) {
        var grid = new TileMap(cols, rows, 32);
        var rects = new ArrayList<VisualRect>();
        // V02 landmarks: decorative, deliberately non-colliding.
        for (int j=5; j<rows; j+=10) for (int i=5; i<cols; i+=10)
            add(rects, grid, Layer.DECORATION, i+.125f,j+.125f,.75f,.75f,.8f,.38f,.16f);
        for (int j=8; j<rows; j+=10) for (int i=8; i<cols; i+=10)
            add(rects, grid, Layer.DECORATION, i+.125f,j+.125f,.75f,.75f,.28f,.48f,.9f);

        // An overlap fixture is visible both at initial spawn and after TAB centers the map.
        fixture(rects, grid, spawnX, spawnY);
        if (cols/2 != spawnX || rows/2 != spawnY) fixture(rects, grid, cols/2, rows/2);
        return new ExperimentMap(grid, spawnX, spawnY, rects);
    }

    private static void fixture(List<VisualRect> r, TileMap g, int x, int y) {
        // Tan road lies beneath the player and all entities.
        add(r,g,Layer.DECORATION,x-3,y,7,1,.69f,.57f,.36f);
        add(r,g,Layer.DECORATION,x-1,y-2,1,4,.69f,.57f,.36f);
        // A single tree is represented by two rectangles in the same entity layer.
        add(r,g,Layer.ENTITIES,x-2.65f,y+.25f,.5f,1.35f,.48f,.29f,.14f);
        add(r,g,Layer.ENTITIES,x-3,y+1,1.6f,1.2f,.22f,.53f,.27f);
        // NPC deliberately overlaps the initial player when standing on its tile.
        add(r,g,Layer.ENTITIES,x+1.15f,y+.2f,.7f,1.6f,.85f,.43f,.18f);
        // Building body, followed by an independently controlled front overhang.
        add(r,g,Layer.ENTITIES,x+2,y+1,2,2,.64f,.46f,.30f);
        add(r,g,Layer.FOREGROUND,x+.35f,y+.55f,3.65f,.45f,.52f,.32f,.74f);
    }

    private static void add(List<VisualRect> r, TileMap g, Layer layer,
                            float x,float y,float width,float height,float red,float green,float blue) {
        int t=g.tileSize();
        r.add(new VisualRect(layer,x*t,y*t,width*t,height*t,red,green,blue));
    }
}
