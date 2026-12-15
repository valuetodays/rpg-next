package com.valuetodays.rpgnext.core.item;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.character.GrowthDefinition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {
    @Test void bagIsImmutableAndBoundsAreStrict() {
        var bag = Inventory.empty().add("herb", 99);
        assertThrows(IllegalArgumentException.class, () -> bag.add("herb", 1));
        assertThrows(IllegalArgumentException.class, () -> bag.remove("herb", 100));
        assertEquals(99, bag.count("herb"));
        assertEquals(Map.of(), bag.remove("herb", 99).counts());
    }

    @Test void equipmentNeverBecomesPermanentAndMedicineClamps() {
        var growth = new GrowthDefinition("hero", "Hero", true, List.of(
            new GrowthDefinition.Level(0, new Attributes(20, 10, 5, 3, 4), List.of()),
            new GrowthDefinition.Level(10, new Attributes(25, 12, 7, 4, 5), List.of())));
        var state = new CharacterState(growth, 0, Attributes.ZERO, 10, 2, Set.of(BattleEngine.Status.POISON));
        var gear = new ItemDefinition.Equipment("charm", "Charm", ItemDefinition.Slot.ACCESSORY,
            new Attributes(5, 2, 3, 0, 0), Set.of("hero"));
        var equipped = state.equip(gear);
        assertEquals(25, equipped.battleEntry().definition().maxHp());
        assertEquals(8, equipped.battleEntry().definition().attack());
        var medicine = new ItemDefinition.Medicine("pill", "Pill", 99, 99, true, new Attributes(2, 0, 1, 0, 0));
        var next = equipped.use(medicine).gainExperience(10).unequip(gear.slot());
        assertEquals(27, next.battleEntry().definition().maxHp());
        assertEquals(27, next.hp());
        assertEquals(8, next.battleEntry().definition().attack());
        assertEquals(12, next.mp());
        assertTrue(next.statuses().isEmpty());
        assertEquals(new Attributes(2, 0, 1, 0, 0), next.permanent());
        assertTrue(next.equipment().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> next.use(
            new ItemDefinition.Medicine("heal", "Heal", 1, 0, false, Attributes.ZERO)));
    }
}
