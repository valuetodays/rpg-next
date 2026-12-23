package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ShopMarkerPlaythroughTest {
    @TempDir Path directory;

    @Test void actualPharmacyMarkersFollowDialogueTradeAndSaveReload() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertEquals(List.of("equipment_shop"), p.game.shopMarkers().stream().map(m -> m.eventId()).toList());
        p.door("pharmacy_door", "M03", "player");
        var targets = p.game.runtime().map().regions().get("pharmacy_shop").tiles();
        var initial = p.game.shopMarkers().getFirst();
        assertEquals(1, p.game.shopMarkers().size());
        assertFalse(initial.tiles().isEmpty());
        assertTrue(targets.containsAll(initial.tiles()));
        assertNull(initial.readyTile());
        assertTrue(java.util.Collections.disjoint(initial.tiles(),
            p.game.runtime().map().regions().get("q02_counter").tiles()));
        assertTrue(java.util.Collections.disjoint(initial.tiles(),
            p.game.runtime().map().regions().get("pharmacy_counter").tiles()));

        p.interactRegion("patient_area");
        p.expectEvent("patient_scene");
        assertTrue(p.game.shopMarkers().isEmpty());
        p.drain();
        p.approachInteractionTiles(p.game.shopMarkers().getFirst().tiles());
        var before = p.game.shopMarkers().getFirst();
        assertNotNull(before.readyTile());
        assertTrue(targets.contains(before.readyTile()));
        p.game.pause();
        assertTrue(p.game.shopMarkers().isEmpty());
        p.game.resume();
        assertEquals(before, p.game.shopMarkers().getFirst());
        p.roundTrip(directory.resolve("shop-ready.sav"));
        assertEquals(before, p.game.shopMarkers().getFirst());
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertEquals("青溪药铺", p.game.shop().name());
        assertTrue(p.game.shopMarkers().isEmpty());
        p.game.closeShop();
        assertEquals(before, p.game.shopMarkers().getFirst());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertEquals(List.of("equipment_shop"), p.game.shopMarkers().stream().map(m -> m.eventId()).toList());
        p.door("pharmacy_door", "M03", "player");
        assertEquals(initial.tiles(), p.game.shopMarkers().getFirst().tiles());
    }
}
