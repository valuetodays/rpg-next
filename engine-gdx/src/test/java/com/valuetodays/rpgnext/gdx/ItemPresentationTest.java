package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import com.valuetodays.rpgnext.core.content.GameSave;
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
        assertTrue(ItemPresentation.actions(game, row).isEmpty());
        game.closeInventory();
        assertEquals(GameSession.Mode.PAUSED, game.mode());
        var choices = ItemPresentation.equipmentActions(game, "char_a", Slot.WEAPON);
        assertEquals(1, choices.size());
        game.applyItemOption(choices.getFirst());
        assertTrue(ItemPresentation.rows(game).stream().noneMatch(item -> item.itemId().equals("sword")));
        assertEquals(sword, game.heroState().equipment().get(Slot.WEAPON));
        assertEquals(1, game.owned("sword"));
        assertTrue(ItemPresentation.equipmentPreview(game.heroState(), sword, true).stream()
            .anyMatch(line -> line.contains("攻击 13 > 10 (-3)")));
        var remove = ItemPresentation.equipmentActions(game, "char_a", Slot.WEAPON).getFirst();
        assertTrue(remove.unequip());
        game.applyItemOption(remove);
        assertEquals(1, game.bag().count("sword"));
        assertEquals(before, game.heroState());
        assertEquals(GameSession.Mode.PAUSED, game.mode());
        game.resume();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
    }

    @Test void spareCopyRemainsInBagAndSaveRoundTripPreservesOwnership() throws Exception {
        var game = game();
        var saved = game.snapshot();
        game.restore(new GameSave(saved.world(), saved.characters(), saved.bag().add("sword", 1), saved.silver()));
        game.pause();
        game.applyItemOption(ItemPresentation.equipmentActions(game, "char_a", Slot.WEAPON).getFirst());
        assertEquals(1, ItemPresentation.rows(game).stream().filter(row -> row.itemId().equals("sword"))
            .findFirst().orElseThrow().quantity());
        assertEquals(2, game.owned("sword"));
        assertTrue(ItemPresentation.equipmentActions(game, "char_a", Slot.ARMOR).isEmpty());
        var equipped = game.snapshot();
        game.newGame();
        game.restore(equipped);
        assertEquals(1, game.bag().count("sword"));
        assertEquals(2, game.owned("sword"));
        assertEquals("sword", game.heroState().equipment().get(Slot.WEAPON).id());
        game.pause();
        game.applyItemOption(ItemPresentation.equipmentActions(game, "char_a", Slot.WEAPON).getFirst());
        assertEquals(2, game.bag().count("sword"));
        assertTrue(game.heroState().equipment().isEmpty());
    }

}
