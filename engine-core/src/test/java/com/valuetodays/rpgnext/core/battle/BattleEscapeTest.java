package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.item.Inventory;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleEscapeTest {
    private static Entry party(String id, int speed, Set<Status> statuses) {
        return new Entry(new CombatantDefinition(id, id, PARTY, true, 40, 10, 5, 0, speed),
            40, 10, statuses, List.of());
    }

    private static BattleEngine battle(int chance, Choice choice, Set<Status> status) {
        var enemy = Entry.full(new CombatantDefinition("z", "Z", ENEMY, false, 100, 0, 4, 0, 10),
            List.of(), AiTarget.FIRST);
        return new BattleEngine(List.of(party("a", 20, status), party("b", 5, Set.of()), enemy),
            choice, Inventory.empty(), Map.of(), chance);
    }

    @Test void forbiddenAndDuplicateEscapeRejectWholeBatch() {
        var forbidden = battle(0, n -> 0, Set.of());
        var before = forbidden.combatants();
        assertThrows(IllegalArgumentException.class, () -> forbidden.resolve(List.of(Command.escape("a"), Command.waitTurn("b"))));
        assertEquals(before, forbidden.combatants());
        assertEquals(0, forbidden.round());
        assertFalse(new BattleCommandSelection(forbidden).options().stream().anyMatch(o -> o.command().kind() == Kind.ESCAPE));
        var allowed = battle(100, n -> 0, Set.of());
        assertThrows(IllegalArgumentException.class, () -> allowed.resolve(List.of(Command.escape("a"), Command.escape("b"))));
        assertEquals(0, allowed.round());
    }

    @Test void escapeSuccessStopsRemainingActionsAndRetainsPoisonOnly() {
        var b = battle(100, n -> 0, Set.of(Status.POISON, Status.SEAL));
        var result = b.resolve(List.of(Command.escape("a"), Command.attack("b", "z")));
        assertEquals(Result.ESCAPED, result.result());
        assertEquals(List.of(Outcome.ESCAPE_SUCCEEDED), result.actions().stream().map(ActionRecord::outcome).toList());
        assertEquals(40, b.combatant("a").hp());
        assertEquals(100, b.combatant("z").hp());
        assertEquals(Set.of(Status.POISON), b.combatant("a").statuses());
        assertThrows(IllegalStateException.class, () -> b.resolve(List.of()));
    }

    @Test void failureConsumesOnlyAttemptAndSlowEscapeRetainsEarlierDamage() {
        var b = battle(50, n -> 99, Set.of());
        var result = b.resolve(List.of(Command.escape("a"), Command.attack("b", "z")));
        assertEquals(Result.ONGOING, result.result());
        assertEquals(List.of(Outcome.ESCAPE_FAILED, Outcome.ATTACK, Outcome.ATTACK),
            result.actions().stream().map(ActionRecord::outcome).toList());
        assertEquals(36, b.combatant("a").hp());
        assertEquals(95, b.combatant("z").hp());

        var other = battle(50, n -> 0, Set.of());
        var escaped = other.resolve(List.of(Command.attack("a", "z"), Command.escape("b")));
        assertEquals(Result.ESCAPED, escaped.result());
        assertEquals(List.of(Outcome.ATTACK, Outcome.ATTACK, Outcome.ESCAPE_SUCCEEDED),
            escaped.actions().stream().map(ActionRecord::outcome).toList());
        assertEquals(36, other.combatant("a").hp());
        assertEquals(95, other.combatant("z").hp());
    }

    @Test void sleepPreventsAttemptAndMenuReservesOnlyOneEscape() {
        var b = battle(100, n -> 0, Set.of(Status.SLEEP));
        var result = b.resolve(List.of(Command.escape("a"), Command.waitTurn("b")));
        assertEquals(Result.ONGOING, result.result());
        assertEquals(Outcome.SKIPPED, result.actions().getFirst().outcome());
        var menu = new BattleCommandSelection(battle(100, n -> 0, Set.of()));
        menu.menuMove(-1);
        assertEquals("逃跑", menu.menuEntries().get(menu.menuCursor()).label());
        assertTrue(menu.menuChoose());
        assertEquals(Command.escape("a"), menu.chosen().getFirst());
        assertFalse(menu.menuEntries().getLast().enabled());
        menu.menuBack();
        assertTrue(menu.menuEntries().getLast().enabled());
    }
}
