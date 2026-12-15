package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class InventoryScenarioTest {
    @Test void normalSessionBagEquipmentAndInvalidMedicineAreAtomic() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var game = new GameSession(ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            game.newGame();
            assertEquals(1, game.bag().count("sword"));
            assertThrows(IllegalStateException.class, () -> game.equip("sword", "player"));
            game.openInventory();
            assertEquals(GameSession.Mode.INVENTORY, game.mode());
            assertThrows(IllegalArgumentException.class, () -> game.useItem("herb", "player"));
            assertEquals(2, game.bag().count("herb"));
            game.equip("sword", "player");
            assertEquals(0, game.bag().count("sword"));
            assertEquals(13, game.hero().definition().attack());
            assertThrows(IllegalArgumentException.class, () -> game.equip("sword", "player"));
            game.unequip("player", Slot.WEAPON);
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
