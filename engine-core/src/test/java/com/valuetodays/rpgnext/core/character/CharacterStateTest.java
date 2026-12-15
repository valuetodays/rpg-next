package com.valuetodays.rpgnext.core.character;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import org.junit.jupiter.api.Test;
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

    @Test void invalidGrowthRejected() {
        var a = new Attributes(10, 2, 1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> new GrowthDefinition("x", "x", true,
            List.of(new GrowthDefinition.Level(1, a, List.of()))));
        assertThrows(IllegalArgumentException.class, () -> growth("x", 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new GrowthDefinition("x", "x", true,
            List.of(new GrowthDefinition.Level(0, a, List.of(FIRST)),
                new GrowthDefinition.Level(1, a, List.of(FIRST)))));
    }
}
