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

class BattlePhaseTest {
    private static final CombatantDefinition HERO =
        new CombatantDefinition("hero", "Hero", Side.PARTY, true, 50, 10, 10, 0, 20);
    private static final Entry HERO_ENTRY = Entry.full(HERO, List.of());
    private static final Command HIT = Command.attack("hero", "boss");

    private static Entry enemy(String id, int hp) {
        return Entry.full(new CombatantDefinition(id, id, Side.ENEMY, false, hp, 0, 4, 0, 5), List.of());
    }

    private static BattlePhase change(Trigger trigger, String id) {
        return new BattlePhase(id, trigger, trigger == Trigger.CLEAR ? null : "boss",
            trigger == Trigger.CLEAR ? 0 : 50, List.of(enemy(id, 30)), 0, 0, Cleanse.KEEP);
    }

    private static BattleEngine run(Entry hero, int hp, BattlePhase... phases) {
        return new BattleEngine(List.of(hero, enemy("boss", hp)), bound -> 0,
            Inventory.empty(), Map.of(), 100, List.of(phases));
    }

    @Test
    void lethalHitStopsQueueAndOldReplayKeepsOriginalLineup() {
        var battle = run(HERO_ENTRY, 1, change(Trigger.REPLACE, "form"));
        var round = battle.resolve(List.of(HIT));
        assertEquals(Result.ONGOING, round.result());
        var transition = battle.pendingTransition();
        assertEquals("form", transition.phaseId());
        assertTrue(battle.awaitingCommands().isEmpty());
        assertThrows(IllegalStateException.class, () -> battle.resolve(List.of()));
        assertEquals(1, battle.round());
        battle.confirmTransition(transition);
        assertThrows(IllegalStateException.class, () -> battle.confirmTransition(transition));
        assertEquals(30, battle.combatant("form").hp());
        assertEquals(List.of("hero"), battle.awaitingCommands());
        assertTrue(round.actions().getFirst().after().stream()
            .anyMatch(view -> view.definition().id().equals("boss") && view.hp() == 0));
        assertThrows(IllegalArgumentException.class, () -> battle.resolve(List.of(HIT)));
        assertEquals(1, battle.round());
    }

    @Test
    void retryCannotConsumeAnotherInstancesToken() {
        var phase = change(Trigger.CLEAR, "wave");
        var a = run(HERO_ENTRY, 10, phase);
        var b = run(HERO_ENTRY, 10, phase);
        a.resolve(List.of(HIT));
        b.resolve(List.of(HIT));
        assertThrows(IllegalStateException.class, () -> b.confirmTransition(a.pendingTransition()));
        b.confirmTransition(b.pendingTransition());
        assertEquals(30, b.combatant("wave").hp());
    }

    @Test
    void reinforcementsDoNotActImmediatelyOrConsumeCancelledReservations() {
        var ally = Entry.full(new CombatantDefinition("ally", "Ally", Side.PARTY, true, 40, 0, 5, 0, 10), List.of());
        var hero = new Entry(HERO, 20, 5, Set.of(), List.of());
        var medicine = new Medicine("pill", "Pill", 10, 0, false, Attributes.ZERO);
        var battle = new BattleEngine(List.of(hero, ally, enemy("boss", 20)), bound -> 0,
            new Inventory(Map.of("pill", 1)), Map.of("pill", medicine), 0, List.of(change(Trigger.ADD, "aid")));
        var use = Command.item("ally", "hero", "pill");
        assertEquals(1, battle.resolve(List.of(HIT, use)).actions().size());
        assertEquals(1, battle.bag().count("pill"));
        battle.confirmTransition(battle.pendingTransition());
        assertEquals(10, battle.combatant("boss").hp());
        assertEquals(30, battle.combatant("aid").hp());
        assertEquals(20, battle.combatant("hero").hp());
        battle.resolve(List.of(HIT, use));
        assertEquals(0, battle.bag().count("pill"));
        assertEquals(2, battle.round());
    }

    @Test
    void temporaryBuffExpiresExactlyOnceAcrossClearAndWait() {
        var up = new SkillDefinition("up", "Up", 2, SkillDefinition.Effect.BUFF, 0,
            SkillDefinition.Target.SELF, 2, 20, 0, 0);
        var battle = run(Entry.full(HERO, List.of(up)), 12, change(Trigger.CLEAR, "wave"));
        battle.resolve(List.of(Command.skill("hero", "hero", "up")));
        battle.resolve(List.of(HIT));
        battle.confirmTransition(battle.pendingTransition());
        assertEquals(8, battle.combatant("hero").mp());
        assertEquals(3L, battle.combatant("hero").modifiers().get("up").expiresAfterRound());
        var third = battle.resolve(List.of(Command.attack("hero", "wave")));
        assertEquals(18, battle.combatant("wave").hp());
        assertEquals(1, third.actions().stream().filter(a -> a.outcome() == BattleEngine.Outcome.STATUS_EXPIRED).count());
        assertTrue(battle.combatant("hero").modifiers().isEmpty());
    }

    @Test
    void poisonPrecedesCappedRecoveryAndTemporaryCleanseKeepsPoison() {
        for (var cleanse : List.of(Cleanse.TEMPORARY, Cleanse.ALL)) {
            var hero = new Entry(HERO, 40, 5, Set.of(Status.POISON, Status.SEAL), List.of());
            var phase = new BattlePhase("next", Trigger.CLEAR, null, 0, List.of(enemy("wave", 10)),
                5, Integer.MAX_VALUE, cleanse);
            var battle = run(hero, 10, phase);
            battle.resolve(List.of(HIT));
            assertEquals(30, battle.combatant("hero").hp());
            battle.confirmTransition(battle.pendingTransition());
            var view = battle.combatant("hero");
            assertEquals(35, view.hp());
            assertEquals(10, view.mp());
            assertEquals(cleanse == Cleanse.ALL ? Set.of() : Set.of(Status.POISON), view.statuses());
            assertEquals(Result.VICTORY, battle.resolve(List.of(Command.attack("hero", "wave"))).result());
            assertNull(battle.pendingTransition());
        }
    }

    @Test
    void escapeAndDefeatBypassPendingPhases() {
        var phase = change(Trigger.CLEAR, "wave");
        var escape = run(HERO_ENTRY, 20, phase);
        assertEquals(Result.ESCAPED, escape.resolve(List.of(Command.escape("hero"))).result());
        assertNull(escape.pendingTransition());
        var loss = run(new Entry(HERO, 1, 5, Set.of(), List.of()), 20, phase);
        assertEquals(Result.DEFEAT, loss.resolve(List.of(Command.waitTurn("hero"))).result());
        assertNull(loss.pendingTransition());
    }

    @Test
    void completeGroupCastLandsBeforeReplacementAndFallenAllyStaysDown() {
        var burst = new SkillDefinition("burst", "Burst", 3, SkillDefinition.Effect.DAMAGE, 1,
            SkillDefinition.Target.ALL_ENEMIES);
        var fallen = new Entry(new CombatantDefinition("ally", "Ally", Side.PARTY, true, 20, 0, 1, 0, 1),
            0, 0, Set.of(), List.of());
        var phase = new BattlePhase("form", Trigger.REPLACE, "boss", 50, List.of(enemy("form", 40)),
            20, 0, Cleanse.KEEP);
        var battle = new BattleEngine(List.of(Entry.full(HERO, List.of(burst)), fallen,
            enemy("boss", 1), enemy("guard", 30)), bound -> 0, Inventory.empty(), Map.of(), 0, List.of(phase));
        var round = battle.resolve(List.of(Command.skill("hero", null, "burst")));
        assertEquals(2, round.actions().getFirst().impacts().size());
        assertEquals(19, battle.combatant("guard").hp());
        battle.confirmTransition(battle.pendingTransition());
        assertEquals(40, battle.combatant("form").hp());
        assertEquals(7, battle.combatant("hero").mp());
        assertEquals(0, battle.combatant("ally").hp());
        assertEquals(List.of("hero"), battle.awaitingCommands());
    }

    @Test
    void allOrderedSplitsReproduceIsolatedTwoWaveControl() {
        for (int split = 1; split < 60; split++) {
            var phase = new BattlePhase("wave", Trigger.CLEAR, null, 0, List.of(enemy("wave", 60 - split)),
                0, 0, Cleanse.KEEP);
            var battle = run(HERO_ENTRY, split, phase);
            String target = "boss";
            while (battle.result() == Result.ONGOING && battle.round() < 10) {
                battle.resolve(List.of(Command.attack("hero", target)));
                if (battle.pendingTransition() != null) {
                    assertEquals("boss", target);
                    battle.confirmTransition(battle.pendingTransition());
                    target = "wave";
                }
            }
            assertEquals(Result.VICTORY, battle.result());
            assertEquals("wave", target);
            assertEquals(split % 10 == 0 ? 6 : 7, battle.round());
            assertEquals(split % 10 == 0 ? 34 : 30, battle.combatant("hero").hp());
        }
    }

    @Test
    void invalidPhaseGraphsFailAtConstruction() {
        var wave = change(Trigger.CLEAR, "wave");
        assertThrows(IllegalArgumentException.class, () -> run(HERO_ENTRY, 5, wave, wave));
        assertThrows(IllegalArgumentException.class, () -> run(HERO_ENTRY, 5, wave, change(Trigger.ADD, "aid")));
        assertThrows(IllegalArgumentException.class, () -> run(HERO_ENTRY, 5, change(Trigger.ADD, "boss")));
        assertThrows(IllegalArgumentException.class, () -> run(HERO_ENTRY, 5, change(Trigger.REPLACE, "hero")));
    }
}
