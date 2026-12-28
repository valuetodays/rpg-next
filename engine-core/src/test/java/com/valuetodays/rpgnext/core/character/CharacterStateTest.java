package com.valuetodays.rpgnext.core.character;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Map;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CharacterStateTest {
    private static final SkillDefinition FIRST = new SkillDefinition("first", "first", 1,
        SkillDefinition.Effect.DAMAGE, 2);
    private static final SkillDefinition SECOND = new SkillDefinition("second", "second", 2,
        SkillDefinition.Effect.HEAL, 4);

    private static GrowthDefinition growth(String id, long second, long third) {
        return new GrowthDefinition(id, id, true, List.of(
            new GrowthDefinition.Level(0, new Attributes(20, 5, 4, 2, 3), List.of(FIRST)),
            new GrowthDefinition.Level(second, new Attributes(25, 8, 7, 3, 4), List.of(SECOND)),
            new GrowthDefinition.Level(third, new Attributes(30, 10, 9, 4, 5), List.of())));
    }

    @Test void multiLevelGainPreservesPermanentAndCurrentResources() {
        var state = CharacterState.start(growth("hero", 10, 30), 1)
            .gainPermanent(new Attributes(3, 2, 4, 0, 1));
        var before = state.battleEntry();
        var damaged = new BattleEngine.View(before.definition(), 7, 2,
            Set.of(BattleEngine.Status.POISON, BattleEngine.Status.SLEEP), before.skills());
        state = state.afterBattle(damaged).gainExperience(40);
        assertEquals(3, state.level());
        assertEquals(40, state.experience());
        assertEquals(33, state.battleEntry().definition().maxHp());
        assertEquals(12, state.battleEntry().definition().maxMp());
        assertEquals(13, state.battleEntry().definition().attack());
        assertEquals(6, state.battleEntry().definition().speed());
        assertEquals(7, state.hp());
        assertEquals(2, state.mp());
        assertEquals(Set.of(BattleEngine.Status.POISON), state.statuses());
        assertEquals(List.of(FIRST, SECOND), state.battleEntry().skills());
    }

    @Test void independentChainsAndHigherLevelJoin() {
        var hero = CharacterState.start(growth("hero", 10, 30), 1).gainExperience(20);
        var ally = CharacterState.start(growth("ally", 30, 50), 1).gainExperience(20);
        assertEquals(2, hero.level());
        assertEquals(1, ally.level());
        var late = CharacterState.start(growth("late", 30, 50), 3);
        assertEquals(50, late.experience());
        assertEquals(30, late.hp());
        assertEquals(List.of(FIRST, SECOND), late.battleEntry().skills());
        assertEquals(3, late.gainExperience(1_000).level());
        assertThrows(IllegalArgumentException.class, () -> late.gainExperience(-1));
    }

    @Test void scriptedRecoveryCapsResourcesAndPreservesOtherState() {
        var base = CharacterState.start(growth("hero", 10, 30), 1)
            .gainPermanent(new Attributes(3, 2, 1, 0, 0));
        var damaged = new CharacterState(base.growth(), base.experience(), base.permanent(),
            5, 1, Set.of(BattleEngine.Status.POISON), base.equipment());
        var partial = damaged.recover(4, 2, false, false);
        assertEquals(9, partial.hp());
        assertEquals(3, partial.mp());
        assertEquals(damaged.statuses(), partial.statuses());
        var restored = partial.recover(Integer.MAX_VALUE, Integer.MAX_VALUE, true, false);
        assertEquals(23, restored.hp());
        assertEquals(7, restored.mp());
        assertTrue(restored.statuses().isEmpty());
        assertEquals(base.permanent(), restored.permanent());
        assertEquals(base.experience(), restored.experience());
        assertEquals(base.equipment(), restored.equipment());
        assertEquals(restored, restored.recover(5, 5, true, false));
        var fallen = new CharacterState(base.growth(), base.experience(), base.permanent(), 0, 1,
            Set.of(BattleEngine.Status.POISON), base.equipment());
        assertEquals(fallen, fallen.recover(9, 5, true, false));
        var revived = fallen.recover(3, 2, true, true);
        assertEquals(3, revived.hp());
        assertEquals(3, revived.mp());
        assertTrue(revived.statuses().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> fallen.recover(0, 1, true, true));
        assertThrows(IllegalArgumentException.class, () -> fallen.recover(-1, 1, true, false));
        assertThrows(IllegalArgumentException.class, () -> fallen.recover(0, 0, false, false));
    }

    @Test void permanentGainNeverRefillsAndRejectsOverflow() {
        var before = CharacterState.start(growth("hero", 10, 30), 1);
        var after = before.gainPermanent(new Attributes(2, 3, 4, 5, 6));
        assertEquals(before.hp(), after.hp());
        assertEquals(before.mp(), after.mp());
        assertEquals(22, after.battleEntry().definition().maxHp());
        assertEquals(8, after.battleEntry().definition().maxMp());
        assertEquals(8, after.battleEntry().definition().attack());
        assertEquals(7, after.battleEntry().definition().defense());
        assertEquals(9, after.battleEntry().definition().speed());
        assertThrows(ArithmeticException.class, () -> after.gainPermanent(new Attributes(Integer.MAX_VALUE, 0, 0, 0, 0)));
    }

    @Test void invalidGrowthRejected() {
        var a = new Attributes(10, 2, 1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> new GrowthDefinition("x", "x", true,
            List.of(new GrowthDefinition.Level(1, a, List.of()))));
        assertThrows(IllegalArgumentException.class, () -> growth("x", 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new GrowthDefinition("x", "x", true,
            List.of(new GrowthDefinition.Level(0, a, List.of(FIRST)),
                new GrowthDefinition.Level(1, a, List.of(FIRST)))));
    }
    private static final SkillDefinition INDEPENDENT = new SkillDefinition("independent", "independent", 1,
        SkillDefinition.Effect.DAMAGE, 3);

    @Test void independentLearningLeavesOtherStateAndOriginalUntouched() {
        var base = CharacterState.start(growth("hero", 10, 30), 1);
        var state = new CharacterState(base.growth(), base.experience(), base.permanent(), 5, 2,
            Set.of(BattleEngine.Status.POISON), base.equipment());
        var learned = state.learnSkill(INDEPENDENT);
        assertEquals(List.of(FIRST), state.skills());
        assertTrue(state.learnedSkills().isEmpty());
        assertFalse(state.hasSkill(INDEPENDENT.id()));
        assertTrue(learned.hasSkill(INDEPENDENT.id()));
        assertTrue(learned.hasSkill(FIRST.id()));
        assertEquals(List.of(FIRST, INDEPENDENT), learned.battleEntry().skills());
        assertEquals(List.of(INDEPENDENT), learned.learnedSkills());
        assertEquals(state.growth(), learned.growth());
        assertEquals(state.experience(), learned.experience());
        assertEquals(state.permanent(), learned.permanent());
        assertEquals(state.hp(), learned.hp());
        assertEquals(state.mp(), learned.mp());
        assertEquals(state.statuses(), learned.statuses());
        assertEquals(state.equipment(), learned.equipment());
        assertEquals(state.battleEntry().definition(), learned.battleEntry().definition());
        assertThrows(IllegalArgumentException.class, () -> learned.learnSkill(INDEPENDENT));
        assertThrows(IllegalArgumentException.class, () -> learned.learnSkill(FIRST));
        assertThrows(UnsupportedOperationException.class, () -> learned.learnedSkills().clear());
        assertThrows(UnsupportedOperationException.class, () -> learned.skills().clear());
    }

    @Test void earlyLearningOfFutureGrowthSkillIsDeduplicatedOnLevelUp() {
        var base = CharacterState.start(growth("hero", 10, 30), 1);
        var learned = base.learnSkill(INDEPENDENT).learnSkill(SECOND);
        assertEquals(List.of(FIRST, INDEPENDENT, SECOND), learned.skills());
        var upgraded = learned.gainExperience(10);
        assertEquals(2, upgraded.level());
        assertEquals(List.of(FIRST, SECOND, INDEPENDENT), upgraded.battleEntry().skills());
        assertEquals(List.of(INDEPENDENT, SECOND), upgraded.learnedSkills());
        assertThrows(IllegalArgumentException.class, () -> upgraded.learnSkill(SECOND));
        assertEquals(List.of(FIRST, SECOND), base.gainExperience(10).skills());
    }

    @Test void independentSkillsSurviveAllCharacterTransformations() {
        var base = CharacterState.start(growth("hero", 10, 30), 1).learnSkill(INDEPENDENT);
        var before = base.battleEntry();
        var battle = base.afterBattle(new BattleEngine.View(before.definition(), 4, 1,
            Set.of(BattleEngine.Status.POISON, BattleEngine.Status.SLEEP), before.skills()));
        var bonus = battle.gainPermanent(new Attributes(1, 0, 1, 0, 0));
        var gear = new Equipment("coat", "coat", Slot.ARMOR, new Attributes(0, 0, 0, 1, 0), Set.of());
        var equipped = bonus.equip(gear);
        var unequipped = equipped.unequip(Slot.ARMOR);
        var recovered = unequipped.recover(1, 1, false, false);
        var medicine = new Medicine("medicine", "medicine", 2, 0, true, Attributes.ZERO);
        var medicated = recovered.use(medicine);
        var rested = medicated.restoredAtCamp();
        for (var state : List.of(battle, bonus, equipped, unequipped, recovered, medicated, rested)) {
            assertEquals(List.of(INDEPENDENT), state.learnedSkills());
            assertEquals(List.of(FIRST, INDEPENDENT), state.battleEntry().skills());
        }
        assertEquals(Set.of(BattleEngine.Status.POISON), battle.statuses());
        assertTrue(medicated.statuses().isEmpty());
        assertEquals(rested.battleEntry().definition().maxHp(), rested.hp());
        assertThrows(IllegalArgumentException.class, () -> base.afterBattle(new BattleEngine.View(
            before.definition(), 4, 1, Set.of(), List.of(FIRST))));
    }

    @Test void independentLearningRejectsInvalidListsAndConflictingDefinitions() {
        var growth = growth("hero", 10, 30);
        var base = CharacterState.start(growth, 1);
        var conflict = new SkillDefinition(SECOND.id(), "other", 2, SkillDefinition.Effect.HEAL, 9);
        assertThrows(IllegalArgumentException.class, () -> base.learnSkill(conflict));
        assertThrows(IllegalArgumentException.class, () -> new CharacterState(growth, 0, Attributes.ZERO,
            20, 5, Set.of(), Map.of(), List.of(INDEPENDENT, INDEPENDENT)));
        var mutable = new ArrayList<>(List.of(INDEPENDENT));
        var copied = new CharacterState(growth, 0, Attributes.ZERO, 20, 5, Set.of(), Map.of(), mutable);
        mutable.clear();
        assertEquals(List.of(INDEPENDENT), copied.learnedSkills());
        var many = new ArrayList<SkillDefinition>();
        for (int i = 0; i < CharacterState.MAX_LEARNED_SKILLS; i++) {
            many.add(new SkillDefinition("trial_" + i, "trial", 1, SkillDefinition.Effect.DAMAGE, 1));
        }
        var full = new CharacterState(growth, 0, Attributes.ZERO, 20, 5, Set.of(), Map.of(), many);
        assertEquals(CharacterState.MAX_LEARNED_SKILLS, full.learnedSkills().size());
        assertThrows(IllegalArgumentException.class, () -> full.learnSkill(INDEPENDENT));
        assertThrows(NullPointerException.class, () -> base.learnSkill(null));
    }

}
