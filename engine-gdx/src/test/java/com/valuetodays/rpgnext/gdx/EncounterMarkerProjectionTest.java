package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EncounterMarkerProjectionTest {
    @Test void unrepresentedEncounterKeepsOneStableWalkableAnchor() {
        var tiles = new LinkedHashSet<TilePosition>();
        for (int x = 0; x < 10; x++) {
            for (int y = 0; y < 7; y++) {
                tiles.add(new TilePosition(x, y));
            }
        }
        var marker = new GameSession.Marker("ordinary", "巡守", tiles);
        var center = new TilePosition(4, 3);
        var projected = EncounterMarkerProjection.project(marker, Set.of(new TilePosition(10, 3)), tile -> true)
            .orElseThrow();
        assertEquals(new EncounterMarkerProjection.Marker("ordinary", "巡守", center), projected);
        assertEquals(new TilePosition(5, 3),
            EncounterMarkerProjection.project(marker, Set.of(), tile -> !tile.equals(center)).orElseThrow().anchor());
        assertEquals(70, marker.tiles().size(), "Projection cannot shrink the logical trigger region");
    }

    @Test void authoredHostileInsideRegionSuppressesOnlyTheSyntheticCue() {
        var actor = new TilePosition(2, 3);
        var otherTile = new TilePosition(2, 4);
        var marker = new GameSession.Marker("scene", "遭遇", Set.of(actor, otherTile));
        assertTrue(EncounterMarkerProjection.project(marker, Set.of(actor), tile -> true).isEmpty());
        assertEquals(actor, EncounterMarkerProjection.project(marker, Set.of(new TilePosition(2, 2)), tile -> true)
            .orElseThrow().anchor());
        assertEquals(Set.of(actor, otherTile), marker.tiles());
    }

    @Test void singleTileAndNonWalkableRegionsDoNotInventNewTiles() {
        var tile = new TilePosition(5, 3);
        var marker = new GameSession.Marker("ambush", "拦路人", Set.of(tile));
        assertEquals(tile, EncounterMarkerProjection.project(marker, Set.of(), ignored -> true).orElseThrow().anchor());
        assertTrue(EncounterMarkerProjection.project(marker, Set.of(), ignored -> false).isEmpty());
    }
}
