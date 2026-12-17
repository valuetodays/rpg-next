package com.valuetodays.rpgnext.core.character;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static org.junit.jupiter.api.Assertions.*;

class EquipmentPercentageTest {
    private static GrowthDefinition growth(SkillDefinition... skills) {
        return new GrowthDefinition("hero", "Hero", true, List.of(
            new GrowthDefinition.Level(0, new Attributes(20, 10, 10, 5, 7), List.of(skills)),
            new GrowthDefinition.Level(10, new Attributes(30, 15, 20, 10, 9), List.of())));
    }

    @Test void equipmentAndTemporaryPercentagesShareBaseAndRoundOnce() {
        var buff = new SkillDefinition("buff", "Buff", 1, SkillDefinition.Effect.BUFF, 0,
            SkillDefinition.Target.SELF, 1, 5, 0, 0);
        var state = CharacterState.start(growth(buff), 1)
            .gainPermanent(new Attributes(0, 0, 1, 0, 0))
            .equip(new Equipment("sword", "Sword", Slot.WEAPON, new Attributes(0, 0, 3, 0, 0),
                Set.of("hero"), new Attributes(0, 0, 5, 0, 0)));
        assertEquals(14, state.battleEntry().definition().attack());
        var battle = new BattleEngine(List.of(state.battleEntry(), Entry.full(
            new CombatantDefinition("enemy", "Enemy", CombatantDefinition.Side.ENEMY, false, 100, 0, 1, 0, 1),
            List.of())), n -> 0);
        battle.resolve(List.of(Command.skill("hero", "hero", "buff")));
        assertEquals(15, battle.combatant("hero").definition().attack()); // floor(11*1.10)+3
        battle.resolve(List.of(Command.waitTurn("hero")));
        assertEquals(14, battle.combatant("hero").definition().attack());
        assertTrue(battle.combatant("hero").modifiers().isEmpty());
    }

    @Test void equipmentChangesAndGrowthRecomputeAllFiveAttributesWithoutRefilling() {
        var charm = new Equipment("charm", "Charm", Slot.ACCESSORY, new Attributes(2, 1, 3, 0, 0),
            Set.of(), new Attributes(50, 50, 20, 20, 20));
        var shoes = new Equipment("shoes", "Shoes", Slot.SHOES, Attributes.ZERO,
            Set.of(), new Attributes(0, 0, 30, 0, 30));
        var state = CharacterState.start(growth(), 1).equip(charm).equip(shoes);
        var d = state.battleEntry().definition();
        assertEquals(new Attributes(32, 16, 18, 6, 10), new Attributes(d.maxHp(), d.maxMp(), d.attack(), d.defense(), d.speed()));
        assertEquals(20, state.hp());
        assertEquals(10, state.mp());
        state = state.gainExperience(10);
        assertEquals(47, state.battleEntry().definition().maxHp()); // 30*1.5+2
        assertEquals(33, state.battleEntry().definition().attack());
        assertEquals(20, state.hp());
        state = state.restoredAtCamp();
        assertEquals(47, state.hp());
        assertEquals(23, state.mp());
        state = state.unequip(Slot.ACCESSORY);
        assertEquals(30, state.hp());
        assertEquals(15, state.mp());
        assertEquals(26, state.battleEntry().definition().attack());
        assertEquals(11, state.battleEntry().definition().speed());
        assertEquals(Attributes.ZERO, state.permanent());
    }

    @Test void legacyEquipmentAndOverflowAreExplicit() {
        var old = new Equipment("old", "Old", Slot.ARMOR, new Attributes(1, 0, 2, 0, 0), Set.of());
        assertEquals(Attributes.ZERO, old.percent());
        var state = CharacterState.start(growth(), 1);
        assertEquals(12, state.equip(old).battleEntry().definition().attack());
        assertThrows(IllegalArgumentException.class, () -> new Equipment("bad", "Bad", Slot.ARMOR,
            Attributes.ZERO, Set.of(), new Attributes(101, 0, 0, 0, 0)));
        assertThrows(ArithmeticException.class, () -> state.equip(new Equipment("overflow", "Overflow", Slot.ARMOR,
            new Attributes(Integer.MAX_VALUE, 0, 0, 0, 0), Set.of(), new Attributes(100, 0, 0, 0, 0))));
        assertTrue(state.equipment().isEmpty());
    }

    @Test void terminalCleanupRestoresEquipmentBaselineAndPersistentCharacter() {
        var buff = new SkillDefinition("buff", "Buff", 1, SkillDefinition.Effect.BUFF, 0,
            SkillDefinition.Target.SELF, 3, 100, 0, 0);
        var state = CharacterState.start(growth(buff), 1).equip(new Equipment("sword", "Sword",
            Slot.WEAPON, new Attributes(0, 0, 3, 0, 0), Set.of("hero"), new Attributes(0, 0, 50, 0, 0)));
        var battle = new BattleEngine(List.of(state.battleEntry(), Entry.full(
            new CombatantDefinition("enemy", "Enemy", CombatantDefinition.Side.ENEMY, false, 20, 0, 1, 0, 1),
            List.of())), n -> 0);
        battle.resolve(List.of(Command.skill("hero", "hero", "buff")));
        assertEquals(28, battle.combatant("hero").definition().attack());
        assertEquals(Result.VICTORY, battle.resolve(List.of(Command.attack("hero", "enemy"))).result());
        assertEquals(state.battleEntry().definition(), battle.combatant("hero").definition());
        var restored = state.afterBattle(battle.combatant("hero"));
        assertEquals(18, restored.battleEntry().definition().attack());
        assertEquals(state.equipment(), restored.equipment());
        assertEquals(9, restored.mp());
    }
}
