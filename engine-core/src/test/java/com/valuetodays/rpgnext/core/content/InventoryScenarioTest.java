package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class InventoryScenarioTest {
    @Test void percentageEquipmentConfigAndStableSaveUseOnlyEquipmentIdentity() throws Exception {
        String source;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String changed = source.replace("item.sword.bonus.attack=3", "item.sword.bonus.attack=3\nitem.sword.percent.attack=25");
        var game = new GameSession(ContentLoader.load(new java.io.StringReader(changed)));
        game.newGame();
        game.openInventory();
        game.equip("sword", "char_a");
        game.closeInventory();
        assertEquals(15, game.hero().definition().attack());
        var saved = game.snapshot();
        assertEquals("sword", saved.characters().get("char_a").equipment().get(Slot.WEAPON));
        var restored = new GameSession(ContentLoader.load(new java.io.StringReader(changed)));
        restored.restore(saved);
        assertEquals(15, restored.hero().definition().attack());
        assertEquals(saved, restored.snapshot());
        restored.openInventory();
        restored.unequip("char_a", Slot.WEAPON);
        restored.closeInventory();
        assertEquals(10, restored.hero().definition().attack());
        assertEquals(1, restored.bag().count("sword"));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new java.io.StringReader(
            changed.replace("item.sword.percent.attack=25", "item.sword.percent.attack=101"))));
    }

    @Test void normalSessionBagEquipmentAndInvalidMedicineAreAtomic() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var game = new GameSession(ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            game.newGame();
            assertEquals(1, game.bag().count("sword"));
            assertThrows(IllegalStateException.class, () -> game.equip("sword", "char_a"));
            game.openInventory();
            assertEquals(GameSession.Mode.INVENTORY, game.mode());
            assertThrows(IllegalArgumentException.class, () -> game.useItem("herb", "char_a"));
            assertEquals(2, game.bag().count("herb"));
            game.equip("sword", "char_a");
            assertEquals(0, game.bag().count("sword"));
            assertEquals(13, game.hero().definition().attack());
            assertThrows(IllegalArgumentException.class, () -> game.equip("sword", "char_a"));
            game.unequip("char_a", Slot.WEAPON);
            assertEquals(1, game.bag().count("sword"));
            assertEquals(10, game.hero().definition().attack());
            game.closeInventory();
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            game.newGame();
            assertEquals(2, game.bag().count("herb"));
            assertTrue(game.heroState().equipment().isEmpty());
        }
    }
}
