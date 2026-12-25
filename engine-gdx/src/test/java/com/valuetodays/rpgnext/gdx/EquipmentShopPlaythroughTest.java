package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.InventoryContent.Price;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentShopPlaythroughTest {
    @TempDir Path directory;

    @Test void catalogSeparatesStockAndPreservesAllPricesAndStartingGear() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var inventory = bundle.base().inventory();
        assertEquals(Set.of("medicine", "equipment"), inventory.shops().keySet());
        assertEquals(Map.of("herb", new Price(5, 2), "tonic", new Price(7, 3),
            "antidote", new Price(4, 2)), inventory.shop("medicine").prices());
        assertEquals(Map.of("sword", new Price(18, 9), "coat", new Price(12, 6),
            "shoes", new Price(10, 5), "charm", new Price(20, 10)), inventory.shop("equipment").prices());
        assertEquals(Map.of("herb", 2, "tonic", 1, "sword", 1), inventory.initial().counts());
        assertEquals(1, inventory.drops("ambush").get("coat"));
    }

    @Test void realIndoorCounterAndPharmacyTradeWithoutPlotAndRoundTrip() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        var flags = Map.copyOf(p.game.runtime().progress().flags());
        var once = Set.copyOf(p.game.runtime().progress().completedOnce());
        var tasks = p.game.storyTasks();
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("equipment_shop_door", "M09", "player");
        var markers = p.game.shopMarkers();
        assertEquals(1, markers.size());
        assertEquals("equipment_shop", markers.getFirst().eventId());
        assertEquals(p.game.runtime().map().regions().get("equipment_shop").tiles(), markers.getFirst().tiles());
        p.talkActor("equipment_vendor", "npc_equipment_vendor_default");
        p.interactRegion("equipment_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertEquals("青溪装备铺", p.game.shop().name());
        assertTrue(p.game.shopMarkers().isEmpty());
        assertEquals(1, p.game.bag().count("sword"));
        assertEquals(0, p.game.silver());
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("sword", true, 1));
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("herb", false, 1));
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("herb", true, 1));
        assertEquals(2, p.game.bag().count("herb"));
        assertEquals(0, p.game.silver());
        p.game.trade("sword", false, 1);
        assertEquals(9, p.game.silver());
        assertEquals(0, p.game.bag().count("sword"));
        p.game.closeShop();
        assertEquals(flags, p.game.runtime().progress().flags());
        assertEquals(once, p.game.runtime().progress().completedOnce());
        assertEquals(tasks, p.game.storyTasks());
        p.roundTrip(directory.resolve("equipment-sale.sav"));

        p.door("exit_equipment_shop", "M01", "from_equipment_shop");
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("pharmacy_shop");
        assertEquals("青溪药铺", p.game.shop().name());
        assertFalse(p.game.shop().prices().containsKey("sword"));
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("shoes", true, 1));
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("sword", false, 1));
        assertEquals(9, p.game.silver());
        p.game.trade("herb", false, 1);
        assertEquals(11, p.game.silver());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("equipment_shop_door", "M09", "player");

        p.interactRegion("equipment_shop");
        p.game.trade("shoes", true, 1);
        assertEquals(1, p.game.silver());
        p.game.closeShop();
        p.game.openInventory();
        p.game.equip("shoes", "char_a");
        p.game.closeInventory();
        assertEquals(1, p.game.owned("shoes"));
        assertEquals(0, p.game.bag().count("shoes"));
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        p.roundTrip(directory.resolve("equipment-equipped.sav"));
        p.interactRegion("equipment_shop");
        assertEquals("青溪装备铺", p.game.shop().name());
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("shoes", false, 1));
        assertEquals(1, p.game.owned("shoes"));
        assertEquals(1, p.game.silver());
        p.game.closeShop();
        assertEquals(flags, p.game.runtime().progress().flags());
        assertEquals(once, p.game.runtime().progress().completedOnce());
        assertEquals(tasks, p.game.storyTasks());
    }
}
