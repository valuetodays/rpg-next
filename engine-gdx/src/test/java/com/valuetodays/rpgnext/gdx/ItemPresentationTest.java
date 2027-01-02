package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Goods;
import com.valuetodays.rpgnext.core.character.Attributes;
import java.util.Set;
import java.util.List;
import static com.valuetodays.rpgnext.gdx.UiRichText.*;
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
        assertTrue(ItemPresentation.details(game, game.content().inventory().item("herb")).stream()
            .anyMatch(line -> line.contains("恢复生命 18")));
        var sword = (Equipment) game.content().inventory().item("sword");
        var row = ItemPresentation.rows(game).stream().filter(item -> item.itemId().equals("sword")).findFirst().orElseThrow();
        assertTrue(ItemPresentation.equipmentPreview(before, sword, false).stream()
            .anyMatch(line -> line.contains("攻击 10 → 13 (+3)")));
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
            .anyMatch(line -> line.contains("攻击 13 → 10 (-3)")));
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

    @Test void everySlotHasADistinctPermanentSevenPixelMark() {
        var patterns = new java.util.HashSet<String>();
        for (var slot : Slot.values()) {
            var mark = EquipmentRows.slotMark(slot);
            assertEquals(slot.name(), mark.name());
            assertEquals(7, mark.pixels.length);
            assertTrue(java.util.Arrays.stream(mark.pixels).allMatch(n -> n >= 0 && n < 128));
            assertTrue(patterns.add(java.util.Arrays.toString(mark.pixels)));
        }
        assertEquals(4, patterns.size());
    }

    @Test void equipmentMarksKeepTextAndSignedChangesInSeparateMeasuredCells() throws Exception {
        var game = game();
        var gear = (Equipment) game.content().inventory().item("sword");
        for (boolean choice : List.of(false, true)) {
            var rows = EquipmentRows.details(game, gear, choice);
            assertEquals(choice ? 5 : 4, rows.size());
            var marks = rows.stream().flatMap(row -> row.cells().stream()).map(EquipmentRows.Cell::mark)
                .filter(java.util.Objects::nonNull).toList();
            assertEquals(List.of(EquipmentRows.Mark.WEAPON, EquipmentRows.Mark.LIFE, EquipmentRows.Mark.ENERGY,
                EquipmentRows.Mark.ATTACK, EquipmentRows.Mark.DEFENSE, EquipmentRows.Mark.SPEED), marks);
            var cell = rows.getFirst().cells().getFirst();
            assertEquals("装备部位：武器", cell.prefix() + cell.text().plainText());
            for (var mark : marks) {
                assertEquals(7, mark.pixels.length);
                assertTrue(java.util.Arrays.stream(mark.pixels).allMatch(n -> n >= 0 && n < 128));
            }
            for (var row : rows) {
                for (int i = 0; i < row.cells().size(); i++) {
                    assertTrue(row.width(i, 1) + row.inset(i, 1) <= row.stride());
                    assertFalse(row.cells().get(i).text().plainText().isBlank());
                }
            }
        }
        for (boolean remove : List.of(false, true)) {
            var member = remove ? game.heroState().equip(gear) : game.heroState();
            var rows = EquipmentRows.preview(ItemPresentation.styledEquipmentPreview(member, gear, remove));
            var attack = rows.get(2).cells().getFirst();
            assertEquals(EquipmentRows.Mark.ATTACK, attack.mark());
            assertEquals(remove ? Tone.NEGATIVE : Tone.POSITIVE, attack.text().spans().getLast().tone());
            assertTrue(attack.text().plainText().endsWith(remove ? "(-3)" : "(+3)"));
            assertEquals(Tone.ZERO, rows.get(3).cells().getFirst().text().spans().getLast().tone());
        }
    }

    @Test void equipmentChangeColorsOnlyParenthesizedDeltaAndLeavesValuesUnchanged() throws Exception {
        var game = game();
        var member = game.heroState();
        var sword = (Equipment) game.content().inventory().item("sword");
        var equip = ItemPresentation.styledEquipmentPreview(member, sword, false);
        assertTrue(equip.stream().flatMap(line -> line.spans().stream())
            .anyMatch(span -> span.equals(new Span("(+3)", Tone.POSITIVE))));
        assertTrue(equip.stream().flatMap(line -> line.spans().stream())
            .anyMatch(span -> span.equals(new Span("(0)", Tone.ZERO))));
        var remove = ItemPresentation.styledEquipmentPreview(member.equip(sword), sword, true);
        assertTrue(remove.stream().flatMap(line -> line.spans().stream())
            .anyMatch(span -> span.equals(new Span("(-3)", Tone.NEGATIVE))));
        assertTrue(equip.stream().anyMatch(line -> line.plainText().contains("攻击 10 → 13 (+3)")));
        assertTrue(remove.stream().anyMatch(line -> line.plainText().contains("攻击 13 → 10 (-3)")));
        assertEquals(member, game.heroState());
    }

    @Test void everyEquipmentAttributeUsesDirectionalArrowAndFontRequiresGlyph() throws Exception {
        var game = game();
        var sword = (Equipment) game.content().inventory().item("sword");
        for (var preview : List.of(ItemPresentation.styledEquipmentPreview(game.heroState(), sword, false),
            ItemPresentation.styledEquipmentPreview(game.heroState().equip(sword), sword, true))) {
            var text = String.join("\n", preview.stream().map(UiRichText::plainText).toList());
            assertEquals(5, text.chars().filter(ch -> ch == '→').count());
            assertFalse(text.contains(" > "));
            assertTrue(text.contains("最大生命"));
            assertTrue(text.contains("内力"));
            assertTrue(text.contains("攻击"));
            assertTrue(text.contains("防御"));
            assertTrue(text.contains("速度"));
        }
        assertTrue(StoryFont.UI_TEXT.contains("→"), "The installed font must contain the required arrow glyph");
    }

    @Test void equipmentSelectionLabelsEffectsAndPreservesEquipAndRemovePreview() throws Exception {
        var game = game();
        var sword = (Equipment) game.content().inventory().item("sword");
        var selection = ItemPresentation.equipmentSelectionDetails(game, sword);
        assertEquals(new Span("效果", Tone.YELLOW), selection.get(1).spans().getFirst());
        var shared = ItemPresentation.styledDetails(game, sword);
        assertEquals(shared.getFirst(), selection.getFirst());
        assertEquals(shared.subList(1, shared.size()), selection.subList(2, selection.size()));
        assertTrue(ItemPresentation.styledEquipmentPreview(game.heroState().equip(sword), sword, true)
            .stream().anyMatch(line -> line.plainText().contains("攻击 13 → 10 (-3)")));
    }

    @Test void unrestrictedAndUndiscoveredWearersHaveDistinctLabels() throws Exception {
        var game = game();
        var coat = new Equipment("armor", "布衣", Slot.ARMOR, Attributes.ZERO, Set.of());
        var secret = new Equipment("hidden", "刀", Slot.WEAPON, Attributes.ZERO, Set.of("char_d"));
        assertEquals("适用人物：全员", ItemPresentation.styledDetails(game, coat).getLast().plainText());
        assertEquals("适用人物：暂无已知人选", ItemPresentation.equipmentSelectionDetails(game, secret).getLast().plainText());
        assertTrue(secret.allows("char_d"));
        assertFalse(secret.allows("char_a"));
        assertTrue("全员暂无已知人选".chars().allMatch(c -> StoryFont.UI_TEXT.indexOf(c) >= 0));
    }

    @Test void allCategoriesHaveDistinctAccentsWithoutChangingDetailTextOrQuantityMeaning() throws Exception {
        var game = game();
        var items = List.of(new Medicine("med", "药", 1, 0, false, Attributes.ZERO),
            new Equipment("weapon", "剑", Slot.WEAPON, Attributes.ZERO, Set.of("char_a")),
            new Equipment("armor", "衣", Slot.ARMOR, Attributes.ZERO, Set.of()),
            new Equipment("shoes", "鞋", Slot.SHOES, Attributes.ZERO, Set.of()),
            new Equipment("accessory", "佩", Slot.ACCESSORY, Attributes.ZERO, Set.of()),
            new Goods("quest", "信", true), new Goods("goods", "物", false));
        assertEquals(7, items.stream().map(ItemPresentation::categoryTone).distinct().count());
        for (var item : items) {
            var details = ItemPresentation.styledDetails(game, item);
            assertEquals(ItemPresentation.details(game, item), details.stream().map(UiRichText::plainText).toList());
            assertEquals(1, details.stream().flatMap(line -> line.spans().stream())
                .filter(span -> span.tone() != Tone.PLAIN).count());
        }
        assertEquals("价格 4 银两  持有 4", ItemPresentation.shopQuantity(4, 4));
        assertEquals("价格 2 银两  持有 0", ItemPresentation.shopQuantity(2, 0));
    }
}
