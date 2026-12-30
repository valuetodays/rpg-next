package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Result;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.battle.BattlePhase.Cleanse;
import com.valuetodays.rpgnext.core.battle.BattlePhase.Trigger;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhasePoisonTest {
    private static final CombatantDefinition HERO =
        new CombatantDefinition("hero", "Hero", Side.PARTY, true, 50, 0, 10, 0, 10);
    private static final Command DEFEND = Command.defend("hero");
    private static final Command USE = Command.item("hero", "hero", "pill");

    private static BattlePhase next(Trigger trigger, int percent, String id) {
        var enemy = new CombatantDefinition(id, id, Side.ENEMY, false, 30, 0, 1, 0, 5);
        return new BattlePhase(id, trigger, "boss", percent, List.of(Entry.full(enemy, List.of())),
            0, 0, Cleanse.KEEP);
    }

    private static BattleEngine duel(int heroHp, int hp, Set<Status> statuses, BattlePhase... phases) {
        var boss = new CombatantDefinition("boss", "Boss", Side.ENEMY, false, hp, 0, 4, 0, 20);
        var pill = new Medicine("pill", "Pill", 10, 0, false, Attributes.ZERO);
        return new BattleEngine(List.of(new Entry(HERO, heroHp, 0, Set.of(), List.of()),
            new Entry(boss, hp, 0, statuses, List.of())), bound -> 0, new Inventory(Map.of("pill", 1)),
            Map.of("pill", pill), 0, List.of(phases));
    }

    @Test
    void poisonThresholdGridUsesPostTickHpAndNeverKills() {
        int hits = 0;
        int cases = 0;
        for (var trigger : List.of(Trigger.ADD, Trigger.REPLACE)) {
            for (int percent = 1; percent <= 99; percent++) {
                var phase = next(trigger, percent, "next");
                for (int hp = 1; hp <= 64; hp++) {
                    var battle = duel(50, hp, Set.of(Status.POISON), phase);
                    var result = battle.resolve(List.of(DEFEND));
                    int remaining = Math.max(1, hp - Math.max(1, hp / 4));
                    boolean reached = remaining <= hp * percent / 100;
                    String context = trigger + " hp=" + hp + " percent=" + percent;
                    assertEquals(Result.ONGOING, result.result(), context);
                    assertEquals(remaining, battle.combatant("boss").hp(), context);
                    assertEquals(BattleEngine.Outcome.POISON, result.actions().get(1).outcome(), context);
                    assertEquals(hp - remaining, result.actions().get(1).amount(), context);
                    assertEquals(reached ? 2 : 3, result.actions().size(), context);
                    assertEquals(reached ? BattleEngine.PhaseCause.THRESHOLD : null, battle.pendingCause(), context);
                    cases++;
                    if (reached) {
                        hits++;
                    }
                }
            }
        }
        assertEquals(12672, cases);
        assertEquals(2980, hits);
        System.out.println("F23_POISON cases=" + cases + " reached=" + hits + " continued=" + (cases - hits));
    }

    @Test
    void retainedPoisonTriggersTwoDistinctRoundsWithoutSpendingCancelledMedicine() {
        var battle = duel(30, 16, Set.of(Status.POISON), next(Trigger.ADD, 75, "guard"),
            next(Trigger.REPLACE, 57, "form"));
        var first = battle.resolve(List.of(USE));
        var token = battle.pendingTransition();
        assertEquals("guard", token.phaseId());
        assertEquals(12, battle.combatant("boss").hp());
        assertThrows(IllegalStateException.class, () -> battle.resolve(List.of(USE)));
        battle.confirmTransition(token);
        assertTrue(battle.combatant("boss").statuses().contains(Status.POISON));
        assertEquals(1, battle.bag().count("pill"));
        var second = battle.resolve(List.of(USE));
        assertEquals(2, second.actions().size());
        assertEquals(9, battle.combatant("boss").hp());
        assertEquals(22, battle.combatant("hero").hp());
        assertEquals("form", battle.pendingTransition().phaseId());
        assertThrows(IllegalStateException.class, () -> battle.confirmTransition(token));
        battle.confirmTransition(battle.pendingTransition());
        assertEquals(30, battle.combatant("form").hp());
        assertTrue(battle.combatant("form").statuses().isEmpty());
        assertEquals(1, battle.bag().count("pill"));
        assertTrue(first.actions().getLast().after().stream()
            .anyMatch(v -> v.definition().id().equals("boss") && v.hp() == 12));
        battle.resolve(List.of(USE));
        assertEquals(0, battle.bag().count("pill"));
        assertEquals(31, battle.combatant("hero").hp());
    }

    @Test
    void sleepSkipsAttackButPoisonStillTriggersReplacement() {
        var battle = duel(50, 16, Set.of(Status.POISON, Status.SLEEP), next(Trigger.REPLACE, 75, "form"));
        var round = battle.resolve(List.of(DEFEND));
        assertEquals(List.of(BattleEngine.Outcome.SKIPPED, BattleEngine.Outcome.POISON),
            round.actions().stream().map(BattleEngine.ActionRecord::outcome).toList());
        assertEquals(50, battle.combatant("hero").hp());
        assertEquals(BattleEngine.PhaseCause.THRESHOLD, battle.pendingCause());
    }

    @Test
    void partyDefeatTakesPrecedenceOverEnemyPoisonThreshold() {
        var battle = duel(4, 16, Set.of(Status.POISON), next(Trigger.ADD, 75, "guard"));
        var round = battle.resolve(List.of(USE));
        assertEquals(Result.DEFEAT, round.result());
        assertEquals(12, battle.combatant("boss").hp());
        assertNull(battle.pendingCause());
        assertNull(battle.pendingTransition());
        assertEquals(1, battle.bag().count("pill"));
        assertThrows(IllegalStateException.class, () -> battle.resolve(List.of()));
    }
}
