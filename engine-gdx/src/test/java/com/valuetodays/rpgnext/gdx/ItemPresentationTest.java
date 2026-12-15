package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static GameSession game() throws Exception {
        try (var source = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(source);
            var game = new GameSession(ContentLoader.load(new InputStreamReader(source, StandardCharsets.UTF_8)));
            game.newGame();
            return game;
        }
    }

    @Test void fullHpMedicineRemainsVisibleAndWeaponPreviewDoesNotMutate() throws Exception {
        var game = game();
        game.pause();
        game.openInventory();
        assertEquals(GameSession.Mode.INVENTORY, game.mode());
        var before = game.heroState();
        var herb = ItemPresentation.rows(game).stream().filter(row -> row.itemId().equals("herb")).findFirst().orElseThrow();
        assertEquals(2, herb.quantity());
        assertTrue(ItemPresentation.actions(game, herb).isEmpty());
        assertTrue(ItemPresentation.details(game.content(), game.content().inventory().item("herb")).stream()
            .anyMatch(line -> line.contains("恢复生命 18")));
        var sword = (Equipment) game.content().inventory().item("sword");
        var row = ItemPresentation.rows(game).stream().filter(item -> item.itemId().equals("sword")).findFirst().orElseThrow();
        assertTrue(ItemPresentation.equipmentPreview(before, sword, false).stream()
            .anyMatch(line -> line.contains("攻击 10 > 13 (+3)")));
        assertEquals(before, game.heroState());
        assertEquals(1, game.bag().count("sword"));
        game.applyItemOption(ItemPresentation.actions(game, row).getFirst());
        var equipped = ItemPresentation.rows(game).stream().filter(item -> item.itemId().equals("sword")).findFirst().orElseThrow();
        assertEquals("player", equipped.equippedActor());
        assertTrue(ItemPresentation.equipmentPreview(game.heroState(), sword, true).stream()
            .anyMatch(line -> line.contains("攻击 13 > 10 (-3)")));
        game.closeInventory();
        assertEquals(GameSession.Mode.PAUSED, game.mode());
        game.resume();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
    }
}
