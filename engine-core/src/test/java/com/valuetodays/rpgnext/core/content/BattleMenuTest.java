package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static com.valuetodays.rpgnext.core.content.BattleCommandSelection.Stage.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleMenuTest {
    private static BattleEngine battle(Set<Status> statuses) {
        var sweep = new SkillDefinition("sweep", "Sweep", 3, SkillDefinition.Effect.DAMAGE, 5,
            SkillDefinition.Target.ALL_ENEMIES);
        var heal = new SkillDefinition("heal", "Heal", 2, SkillDefinition.Effect.HEAL, 4);
        var a = new Entry(new CombatantDefinition("a", "A", PARTY, true, 30, 10, 5, 1, 10),
            20, 10, statuses, List.of(sweep, heal));
        var b = Entry.full(new CombatantDefinition("b", "B", PARTY, true, 30, 10, 5, 1, 9), List.of());
        var z = Entry.full(new CombatantDefinition("z", "Z", ENEMY, false, 40, 0, 2, 1, 1), List.of());
        var herb = new Medicine("herb", "Herb", 10, 0, false, Attributes.ZERO);
        return new BattleEngine(List.of(a, b, z), n -> 0, new Inventory(Map.of("herb", 1)), Map.of("herb", herb));
    }

    @Test void targetHighlightFollowsCursorAndClearsOnBack() {
        var s = new BattleCommandSelection(battle(Set.of()));
        assertNull(s.highlightedTargetId());
        s.menuChoose();
        assertEquals("z", s.highlightedTargetId());
        s.menuBack();
        assertNull(s.highlightedTargetId());
        s.menuMove(1);
        s.menuChoose();
        s.menuMove(1);
        s.menuChoose();
        assertEquals("a", s.highlightedTargetId());
        s.menuMove(1);
        assertEquals("b", s.highlightedTargetId());
        assertTrue(s.chosen().isEmpty());
    }

    @Test void categoryAbilityAndTargetBacktrackWithoutMutation() {
        var b = battle(Set.of());
        var before = b.combatants();
        var s = new BattleCommandSelection(b);
        assertEquals(CATEGORY, s.stage());
        assertEquals(5, s.menuEntries().size());
        assertTrue(s.menuEntries().stream().allMatch(e -> e.abilityKind() == null && e.abilityId() == null));
        s.menuMove(1);
        assertTrue(s.menuChoose());
        assertEquals(ABILITY, s.stage());
        assertEquals(List.of("Sweep  MP 3", "Heal  MP 2"), s.menuEntries().stream()
            .map(BattleCommandSelection.MenuEntry::label).toList());
        assertEquals(List.of("sweep", "heal"), s.menuEntries().stream()
            .map(BattleCommandSelection.MenuEntry::abilityId).toList());
        assertTrue(s.menuEntries().stream().allMatch(e -> e.abilityKind() == Kind.SKILL));
        s.menuMove(1);
        s.menuChoose();
        assertEquals(TARGET, s.stage());
        assertEquals(2, s.menuEntries().size());
        assertTrue(s.menuEntries().stream().allMatch(e -> e.abilityKind() == null && e.abilityId() == null));
        s.menuBack();
        assertEquals(ABILITY, s.stage());
        assertEquals(1, s.menuCursor());
        s.menuBack();
        assertEquals(CATEGORY, s.stage());
        assertEquals(1, s.menuCursor());
        assertTrue(s.chosen().isEmpty());
        assertEquals(before, b.combatants());
        assertEquals(0, b.round());
        s.menuChoose();
        s.menuChoose();
        assertEquals(TARGET, s.stage());
        assertEquals(List.of("全体敌人"), s.menuEntries().stream()
            .map(BattleCommandSelection.MenuEntry::label).toList());
        s.menuChoose();
        assertEquals(List.of(Command.skill("a", null, "sweep")), s.chosen());
        assertEquals("b", s.actorId());
        assertEquals(CATEGORY, s.stage());
        s.menuMove(3);
        s.menuChoose();
        assertEquals(READY, s.stage());
        assertEquals(0, b.round());
        assertEquals(before, b.combatants());
        assertEquals(List.of(Command.skill("a", null, "sweep"), Command.defend("b")), s.commands());
        s.menuBack();
        assertEquals("b", s.actorId());
        assertEquals(1, s.chosen().size());
        s.menuBack();
        assertEquals("a", s.actorId());
        assertTrue(s.chosen().isEmpty());
    }

    @Test void disabledCategoryAndSharedMedicineReservation() {
        var b = battle(Set.of(Status.SEAL));
        var s = new BattleCommandSelection(b);
        s.menuMove(1);
        assertFalse(s.menuEntries().get(1).enabled());
        assertFalse(s.menuChoose());
        assertEquals(CATEGORY, s.stage());
        s.menuMove(1);
        assertTrue(s.menuChoose());
        assertEquals(ABILITY, s.stage());
        assertEquals(Kind.ITEM, s.menuEntries().getFirst().abilityKind());
        assertEquals("herb", s.menuEntries().getFirst().abilityId());
        s.menuChoose();
        assertEquals(TARGET, s.stage());
        s.menuChoose();
        assertEquals(Command.item("a", "a", "herb"), s.chosen().getFirst());
        assertFalse(s.menuEntries().get(2).enabled());
        assertEquals(1, b.bag().count("herb"));
        s.menuBack();
        assertTrue(s.menuEntries().get(2).enabled());
        s.menuMove(2);
        s.menuChoose();
        s.menuBack();
        assertEquals(2, s.menuCursor());
        assertTrue(s.chosen().isEmpty());
    }

    @Test void ordinaryAttackSelectsTargetAndWaitDirectlyCommits() {
        var b = battle(Set.of());
        var s = new BattleCommandSelection(b);
        s.menuChoose();
        assertEquals(TARGET, s.stage());
        s.menuBack();
        assertEquals(CATEGORY, s.stage());
        s.menuChoose();
        s.menuChoose();
        s.menuMove(-1);
        assertEquals(4, s.menuCursor());
        s.menuChoose();
        assertEquals(List.of(Command.attack("a", "z"), Command.waitTurn("b")), s.commands());
        b.resolve(s.commands());
        assertEquals(1, b.round());
    }
}
