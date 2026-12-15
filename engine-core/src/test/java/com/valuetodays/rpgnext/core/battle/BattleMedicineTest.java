package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleMedicineTest {
    private static final Medicine HERB = new Medicine("herb", "Herb", 10, 4, true, Attributes.ZERO);

    private static Entry actor(String id, CombatantDefinition.Side side, int hp, int speed, Set<Status> status) {
        return new Entry(new CombatantDefinition(id, id, side, side == PARTY, 30, 10, 2, 0, speed),
            hp, 1, status, List.of());
    }

    private static BattleEngine battle(Set<Status> userStatus) {
        return new BattleEngine(List.of(actor("a", PARTY, 20, 10, userStatus),
            actor("b", PARTY, 5, 8, Set.of(Status.POISON)),
            actor("z", ENEMY, 30, 1, Set.of())), n -> 0,
            new Inventory(Map.of("herb", 1)), Map.of("herb", HERB));
    }

    @Test void wholeRoundReservationRejectsOversubscriptionAndUiUndoReleases() {
        var b = battle(Set.of());
        var before = b.combatants();
        assertThrows(IllegalArgumentException.class, () -> b.resolve(List.of(
            Command.item("a", "b", "herb"), Command.item("b", "b", "herb"))));
        assertEquals(before, b.combatants());
        assertEquals(0, b.round());
        assertEquals(1, b.bag().count("herb"));
        var select = new BattleCommandSelection(b);
        int option = java.util.stream.IntStream.range(0, select.options().size())
            .filter(i -> select.options().get(i).command().kind() == Kind.ITEM).findFirst().orElseThrow();
        select.move(option);
        select.choose();
        assertTrue(select.options().stream().noneMatch(o -> o.command().kind() == Kind.ITEM));
        select.undo();
        assertTrue(select.options().stream().anyMatch(o -> o.command().kind() == Kind.ITEM));
    }

    @Test void actualUseHealsAndCuresBeforeTargetAction() {
        var b = battle(Set.of(Status.SEAL));
        var result = b.resolve(List.of(Command.item("a", "b", "herb"), Command.waitTurn("b")));
        assertEquals(Outcome.ITEM, result.actions().getFirst().outcome());
        assertEquals(0, b.bag().count("herb"));
        assertEquals(15, b.combatant("b").hp());
        assertEquals(5, b.combatant("b").mp());
        assertTrue(b.combatant("b").statuses().isEmpty());
    }

    @Test void sleepAndDeadTargetDoNotConsumeMedicine() {
        var b = battle(Set.of(Status.SLEEP));
        b.resolve(List.of(Command.item("a", "b", "herb"), Command.waitTurn("b")));
        assertEquals(1, b.bag().count("herb"));
        assertEquals(4, b.combatant("b").hp());

        var killer = Entry.full(new CombatantDefinition("z", "z", ENEMY, false, 30, 0, 50, 0, 30), List.of());
        var dead = new BattleEngine(List.of(actor("a", PARTY, 3, 8, Set.of()),
            actor("b", PARTY, 20, 10, Set.of()), killer), n -> 0,
            new Inventory(Map.of("herb", 1)), Map.of("herb", HERB));
        var result = dead.resolve(List.of(Command.waitTurn("a"), Command.item("b", "a", "herb")));
        assertEquals(0, dead.combatant("a").hp());
        assertEquals(1, dead.bag().count("herb"));
        assertEquals(Outcome.SKIPPED, result.actions().get(1).outcome());
    }
}
