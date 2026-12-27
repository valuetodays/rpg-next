package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.gdx.ExplorationCamera.*;
import static com.valuetodays.rpgnext.gdx.GridInspector.Kind;
import static org.junit.jupiter.api.Assertions.*;

class GridInspectorTest {
    @Test void projectsLiveOccupantsAndClipsEveryLayerAcrossMaps() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        var view = new GridInspector();
        var village = p.game.runtime().map();
        view.select(village);
        var door = village.regions().get("pharmacy_door").tiles().iterator().next();
        assertEquals(Kind.PORTAL, view.trigger(door));
        checkProjection(p, view);
        p.door("pharmacy_door", "M03", "player");
        var pharmacy = p.game.runtime().map();
        view.select(pharmacy);
        assertEquals(Kind.INTERACT, view.trigger(pharmacy.regions().get("patient_area").tiles().iterator().next()));
        var separate = new GridInspector();
        separate.select(pharmacy);
        assertEquals(separate.trigger(door), view.trigger(door));
        checkProjection(p, view);
    }

    private static void checkProjection(ChapterOnePlaythroughTest.Playthrough p, GridInspector view) {
        var initial = p.game.snapshot();
        var runtime = p.game.runtime();
        var actors = runtime.movement().positions();
        var seen = EnumSet.noneOf(Kind.class);
        int size = runtime.map().collision().grid().tileSize();
        for (TilePosition center : actors.values()) {
            view.draw((center.x() + .5f) * size, (center.y() + .5f) * size, actors, (kind, x, y, w, h) -> {
                assertTrue(w > 0 && h > 0);
                assertTrue(x >= VIEW_LEFT && x + w <= VIEW_LEFT + VIEW_WIDTH + .001f);
                assertTrue(y >= VIEW_BOTTOM && y + h <= VIEW_BOTTOM + VIEW_HEIGHT + .001f);
                if (kind == Kind.PLAYER && center.equals(p.player())) {
                    assertEquals(VIEW_LEFT + VIEW_WIDTH / 2, x + w / 2, .001f);
                    assertEquals(VIEW_BOTTOM + VIEW_HEIGHT / 2, y + h / 2, .001f);
                }
                seen.add(kind);
            });
        }
        assertTrue(seen.containsAll(EnumSet.of(Kind.SOLID, Kind.PLAYER, Kind.NPC)));
        assertEquals(initial, p.game.snapshot());
    }
}
