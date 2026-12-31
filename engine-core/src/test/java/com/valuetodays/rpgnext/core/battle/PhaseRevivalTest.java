package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.battle.BattlePhase.Cleanse;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect;
import com.valuetodays.rpgnext.core.battle.SkillDefinition.Target;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhaseRevivalTest {
    private static final SkillDefinition UP =
        new SkillDefinition("up", "Up", 1, Effect.BUFF, 0, Target.SINGLE_ALLY, 2, 50, 50, 50);
    private static final SkillDefinition RAISE = new SkillDefinition("raise", "Raise", 2, Effect.REVIVE, 25);
    private static final SkillDefinition CUT = new SkillDefinition("cut", "Cut", 1, Effect.DAMAGE, 10);

    private static Entry actor(String id, Side side, int attack, int speed, SkillDefinition... skills) {
        return Entry.full(new CombatantDefinition(id, id, side, side == Side.PARTY,
            50, 5, attack, 4, speed), List.of(skills));
    }

    private static BattleEngine opening(Cleanse rule, Effect effect) {
        var control = new SkillDefinition("stop", "Stop", 1, effect, 0, Target.SINGLE_ENEMY, 2, 0, 0, 0);
        var phase = new BattlePhase("next", BattlePhase.Trigger.REPLACE, "boss", 80,
            List.of(actor("guard", Side.ENEMY, 1, 12)), 10, 3, rule);
        var b = new BattleEngine(List.of(actor("a", Side.PARTY, 10, 10, CUT),
            actor("healer", Side.PARTY, 1, 40, UP, RAISE), actor("ally", Side.PARTY, 14, 14),
            actor("boss", Side.ENEMY, 1, 30, control), actor("striker", Side.ENEMY, 100, 25)),
            bound -> 0, Inventory.empty(), Map.of(), 0, List.of(phase));
        var r = b.resolve(List.of(Command.skill("healer", "a", "up"), Command.attack("ally", "boss"),
            Command.skill("a", "boss", "cut")));
        assertEquals(List.of("healer", "boss", "striker", "ally"),
            r.actions().stream().map(BattleEngine.ActionRecord::actorId).toList());
        assertEquals(0, b.combatant("a").hp());
        assertEquals(Map.of(Status.valueOf(effect.name()), 3L), b.combatant("a").statusExpiry());
        assertEquals(3L, b.combatant("a").modifiers().get("up").expiresAfterRound());
        b.confirmTransition(b.pendingTransition());
        assertEquals(0, b.combatant("a").hp());
        assertEquals(List.of("ally", "healer"), b.awaitingCommands());
        assertEquals(5, b.combatant("a").mp());
        return b;
    }

    private static void revive(BattleEngine b) {
        var r = b.resolve(List.of(Command.skill("healer", "a", "raise"), Command.waitTurn("ally")));
        assertTrue(r.actions().getFirst().impacts().getFirst().revived());
        assertTrue(r.actions().stream().noneMatch(a -> a.actorId().equals("a")));
        // The guard picked a living target before the revival. It does not retarget mid-round.
        assertEquals("guard", r.actions().getLast().actorId());
        assertEquals("ally", r.actions().getLast().targetId());
        assertEquals(49, b.combatant("ally").hp());
        assertEquals(25, b.combatant("a").hp());
        assertEquals(List.of("a", "ally", "healer"), b.awaitingCommands());
    }

    @Test
    void retainedSpeedReordersTheNextQueueAndSealExpiresWithTheBuff() {
        var b = opening(Cleanse.KEEP, Effect.SEAL);
        revive(b);
        var view = b.combatant("a");
        assertEquals(Set.of(Status.SEAL), view.statuses());
        assertEquals(new CombatantDefinition("a", "a", Side.PARTY, true, 50, 5, 15, 6, 15), view.definition());
        var commands = List.of(Command.skill("a", "guard", "cut"), Command.waitTurn("ally"), Command.waitTurn("healer"));
        var third = b.resolve(commands).actions();
        assertEquals(List.of("healer", "a", "ally", "guard", "a"),
            third.stream().map(BattleEngine.ActionRecord::actorId).toList());
        assertEquals(Outcome.SKIPPED, third.get(1).outcome());
        assertEquals("skill unavailable", third.get(1).detail());
        assertEquals(5, b.combatant("a").mp());
        assertEquals(Outcome.STATUS_EXPIRED, third.getLast().outcome());
        assertTrue(b.combatant("a").modifiers().isEmpty());
        assertTrue(b.combatant("a").statusExpiry().isEmpty());
        assertTrue(b.combatant("a").statuses().isEmpty());
        var fourth = b.resolve(commands).actions();
        assertEquals(List.of("healer", "ally", "guard", "a"),
            fourth.stream().map(BattleEngine.ActionRecord::actorId).toList());
        assertEquals(Outcome.SKILL, fourth.getLast().outcome());
        assertEquals(4, b.combatant("a").mp());
    }

    @Test
    void confusionOverridesTheNewOrderOnlyIfItSurvivesTheTransition() {
        for (var rule : Cleanse.values()) {
            var b = opening(rule, Effect.CONFUSE);
            revive(b);
            boolean keep = rule == Cleanse.KEEP;
            assertEquals(keep, b.combatant("a").statuses().contains(Status.CONFUSE));
            assertEquals(keep, b.combatant("a").modifiers().containsKey("up"));
            var actions = b.resolve(List.of(Command.defend("a"), Command.waitTurn("ally"),
                Command.waitTurn("healer"))).actions();
            var turn = actions.stream().filter(a -> a.actorId().equals("a")).findFirst().orElseThrow();
            assertEquals(keep ? Outcome.ATTACK : Outcome.DEFEND, turn.outcome());
            assertEquals(keep ? 9 : 0, turn.amount());
            assertTrue(b.combatant("a").statuses().isEmpty());
        }
    }
}
