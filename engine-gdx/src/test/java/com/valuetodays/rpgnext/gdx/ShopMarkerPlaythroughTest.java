package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ShopMarkerPlaythroughTest {
    @TempDir Path directory;

    @Test void actualEquipmentShopLabelDoesNotFollowDifferentReadyTiles() throws Exception {
        // Preserve the A1 real multi-target regression in an isolated external copy, not the current indoor shop.
        var root = directory.resolve("multi-target-a1");
        HistoricalV19.export(root);
        var map = root.resolve("maps/chapter-01/m01-qingxi-village.tmj");
        var source = Files.readString(map).replace("\r\n", "\n");
        String single = "\"name\": \"equipment-shop\",\n          \"type\": \"trigger\",\n"
            + "          \"x\": 992,\n          \"y\": 736,\n          \"width\": 32,";
        assertTrue(source.contains(single));
        String multi = single.replace("\"x\": 992", "\"x\": 960").replace("\"width\": 32", "\"width\": 96");
        Files.writeString(map, source.replace(single, multi));
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(root));
        var initial = p.game.shopMarkers().getFirst();
        var anchor = new TilePosition(31, 12);
        assertEquals(anchor, initial.labelTile());
        for (var target : List.of(new TilePosition(30, 12), new TilePosition(32, 12))) {
            assertTrue(initial.tiles().contains(target));
            p.approachInteractionTiles(Set.of(target));
            var marker = p.game.shopMarkers().getFirst();
            assertEquals(target, marker.readyTile());
            assertEquals(anchor, marker.labelTile());
            assertEquals(initial.tiles(), marker.tiles());
        }
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertTrue(p.game.shopMarkers().isEmpty());
        p.game.closeShop();
        assertEquals(anchor, p.game.shopMarkers().getFirst().labelTile());
    }

    @Test void actualEquipmentSingleCounterRejectsIndoorSideTargets() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("equipment_shop_door", "M09", "player");
        var target = new TilePosition(6, 4);
        var initial = p.game.shopMarkers().getFirst();
        assertEquals(Set.of(target), p.game.runtime().map().regions().get("equipment_shop").tiles());
        assertEquals(Set.of(target), initial.tiles());
        assertEquals(target, initial.labelTile());
        assertEquals(new TilePosition(6, 5), p.game.runtime().movement().position("equipment_vendor"));
        for (var side : List.of(new TilePosition(5, 4), new TilePosition(7, 4))) {
            p.approachInteractionTiles(Set.of(side));
            var marker = p.game.shopMarkers().getFirst();
            assertEquals(target, marker.labelTile());
            assertEquals(Set.of(target), marker.tiles());
            assertNull(marker.readyTile());
            interact(p);
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertNull(p.game.runtime().activeEvent());
        }
        p.approachInteractionTiles(Set.of(target));
        assertEquals(new TilePosition(6, 3), p.player());
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        assertEquals(target, p.game.shopMarkers().getFirst().readyTile());
        interact(p);
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertEquals("青溪装备铺", p.game.shop().name());
        p.game.closeShop();
    }

    @Test void pharmacyMainAndSideRegionsRemainSeparateFromCentralTrade() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        p.openInvestigation();
        var map = p.game.runtime().map();
        var target = new TilePosition(14, 9);
        var origin = new TilePosition(14, 8);
        assertEquals(Set.of(target), map.regions().get("pharmacy_shop").tiles());
        assertEquals(Set.of(new TilePosition(13, 8), new TilePosition(13, 9),
            new TilePosition(15, 8), new TilePosition(15, 9),
            new TilePosition(16, 8), new TilePosition(16, 9)), map.regions().get("pharmacy_counter").tiles());
        assertEquals(Set.of(new TilePosition(11, 9)), map.regions().get("q02_counter").tiles());
        assertEquals(Set.of(new TilePosition(11, 8), new TilePosition(11, 9),
            new TilePosition(12, 8), new TilePosition(12, 9)), map.regions().get("q02_counter_access").tiles());
        assertEquals(new TilePosition(14, 10), p.game.runtime().movement().position("herbalist"));
        assertTrue(map.collision().isWalkable(origin));
        assertFalse(map.collision().isWalkable(target));

        p.approachInteractionTiles(Set.of(target));
        assertEquals(origin, p.player());
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        assertEquals(target, p.game.shopMarkers().getFirst().readyTile());
        interact(p);
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertEquals("青溪药铺", p.game.shop().name());
        p.game.closeShop();
        assertFalse(p.game.runtime().progress().flag("pharmacy_investigated"));

        // The left-hand main inquiry is still available with its original priority and actions.
        p.approachInteractionTiles(Set.of(new TilePosition(13, 8)));
        assertNull(p.game.shopMarkers().getFirst().readyTile());
        interact(p);
        p.expectEvent("pharmacy_evidence_before");
        p.drain();
        p.flag("pharmacy_investigated");
        // Former far-right shop cells cannot open a shop even after the main event is consumed.
        p.approachInteractionTiles(Set.of(new TilePosition(16, 8)));
        assertNull(p.game.shopMarkers().getFirst().readyTile());
        interact(p);
        assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
        assertNull(p.game.runtime().activeEvent());
        p.approachInteractionTiles(Set.of(target));
        assertEquals(origin, p.player());
        interact(p);
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        p.game.closeShop();
    }

    private static void interact(ChapterOnePlaythroughTest.Playthrough p) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    @Test void actualPharmacyMarkersFollowDialogueTradeAndSaveReload() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("pharmacy_door", "M03", "player");
        var targets = p.game.runtime().map().regions().get("pharmacy_shop").tiles();
        var initial = p.game.shopMarkers().getFirst();
        assertEquals(1, p.game.shopMarkers().size());
        assertEquals(Set.of(new TilePosition(14, 9)), targets);
        assertEquals(targets, initial.tiles());
        assertNull(initial.readyTile());
        assertEquals(new TilePosition(14, 9), initial.labelTile());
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
        assertEquals(new TilePosition(14, 8), p.player());
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        assertEquals(new TilePosition(14, 9), before.readyTile());
        assertEquals(initial.labelTile(), before.labelTile());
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
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("equipment_shop_door", "M09", "player");
        assertEquals(List.of("equipment_shop"), p.game.shopMarkers().stream().map(m -> m.eventId()).toList());
        p.door("exit_equipment_shop", "M01", "from_equipment_shop");
        p.door("pharmacy_door", "M03", "player");
        assertEquals(initial.tiles(), p.game.shopMarkers().getFirst().tiles());
        assertEquals(initial.labelTile(), p.game.shopMarkers().getFirst().labelTile());
    }
}
