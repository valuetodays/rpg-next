package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.*;
import static com.valuetodays.rpgnext.core.battle.SkillDefinition.Target.*;
import static org.junit.jupiter.api.Assertions.*;

class SkillTargetTest {
    private static Entry party(String id, int hp, int speed, SkillDefinition... skills) {
        return new Entry(new CombatantDefinition(id, id, PARTY, true, 30, 10, 5, 0, speed),
            hp, 10, Set.of(), List.of(skills));
    }

    private static Entry enemy(String id, int hp, int speed) {
        return Entry.full(new CombatantDefinition(id, id, ENEMY, false, hp, 0, 1, 0, speed), List.of());
    }

    @Test void groupAttackChargesOnceAndProducesOneOrderedCast() {
        var sweep = new SkillDefinition("sweep", "sweep", 3, DAMAGE, 3, ALL_ENEMIES);
        var battle = new BattleEngine(List.of(party("hero", 30, 20, sweep),
            enemy("z", 5, 1), enemy("a", 20, 2)), n -> 0);
        var before = battle.combatants();
        assertThrows(IllegalArgumentException.class, () ->
            battle.resolve(List.of(Command.skill("hero", "a", "sweep"))));
        assertEquals(before, battle.combatants());
        assertEquals(0, battle.round());

        var selector = new BattleCommandSelection(battle);
        var options = selector.options().stream().filter(o -> "sweep".equals(o.command().skillId())).toList();
        assertEquals(1, options.size());
        assertNull(options.getFirst().command().targetId());
        assertEquals(3, options.getFirst().mpCost());

        var round = battle.resolve(List.of(options.getFirst().command()));
        var cast = round.actions().getFirst();
        assertEquals(Outcome.SKILL, cast.outcome());
        assertEquals("sweep", cast.skillId());
        assertEquals(DAMAGE, cast.skillEffect());
        assertNull(cast.targetId());
        assertEquals(List.of("a", "z"), cast.impacts().stream().map(TargetImpact::targetId).toList());
        assertEquals(List.of(-8, -5), cast.impacts().stream().map(TargetImpact::hpDelta).toList());
        assertTrue(cast.affects("a"));
        assertTrue(cast.affects("z"));
        assertFalse(cast.affects("hero"));
        assertEquals(1, round.actions().stream().filter(x -> x.outcome() == Outcome.SKILL).count());
        assertEquals(7, battle.combatant("hero").mp());
        assertEquals(0, battle.combatant("z").hp());
        assertEquals(12, battle.combatant("a").hp());
        assertThrows(UnsupportedOperationException.class, () -> cast.impacts().clear());
    }

    @Test void groupHealingIncludesCasterAndLivingAlliesButNotFallen() {
        var heal = new SkillDefinition("heal", "heal", 4, HEAL, 8, ALL_ALLIES);
        var battle = new BattleEngine(List.of(party("caster", 27, 20, heal), party("friend", 10, 8),
            party("fallen", 0, 7), enemy("enemy", 50, 1)), n -> 0);
        var cast = battle.resolve(List.of(Command.skill("caster", null, "heal"),
            Command.waitTurn("friend"))).actions().getFirst();
        assertEquals(List.of("caster", "friend"), cast.impacts().stream().map(TargetImpact::targetId).toList());
        assertEquals(List.of(3, 8), cast.impacts().stream().map(TargetImpact::hpDelta).toList());
        assertEquals(-4, cast.impacts().getFirst().mpDelta());
        assertEquals(0, battle.combatant("fallen").hp());
        assertEquals(6, battle.combatant("caster").mp());
    }

    @Test void revivalOnlyTargetsFallenAllyAndDoesNotGrantAnExtraTurn() {
        var revive = new SkillDefinition("revive", "revive", 3, REVIVE, 9, SINGLE_ALLY);
        var battle = new BattleEngine(List.of(party("a", 30, 20, revive), party("b", 30, 15, revive),
            party("fallen", 0, 30), enemy("enemy", 50, 1)), n -> 0);
        assertEquals(List.of("fallen"), battle.skillTargets("a", "revive"));
        var options = new BattleCommandSelection(battle).options().stream()
            .filter(o -> "revive".equals(o.command().skillId())).toList();
        assertEquals(List.of("fallen"), options.stream().map(o -> o.command().targetId()).toList());
        assertThrows(IllegalArgumentException.class, () -> battle.resolve(List.of(
            Command.skill("a", "b", "revive"), Command.waitTurn("b"))));
        assertEquals(0, battle.round());
        var round = battle.resolve(List.of(Command.skill("a", "fallen", "revive"),
            Command.skill("b", "fallen", "revive")));
        assertEquals(Outcome.SKILL, round.actions().getFirst().outcome());
        assertTrue(round.actions().getFirst().impacts().getFirst().revived());
        assertEquals(9, round.actions().getFirst().impacts().getFirst().hpDelta());
        assertEquals(Outcome.SKIPPED, round.actions().get(1).outcome());
        assertEquals("revive", round.actions().get(1).skillId());
        assertTrue(round.actions().get(1).impacts().isEmpty());
        assertEquals(7, battle.combatant("a").mp());
        assertEquals(10, battle.combatant("b").mp());
        assertFalse(round.actions().stream().anyMatch(action -> action.actorId().equals("fallen")));
        assertTrue(battle.awaitingCommands().contains("fallen"));
        assertEquals("fallen", battle.resolve(List.of(Command.waitTurn("a"),
            Command.waitTurn("b"), Command.attack("fallen", "enemy"))).actions().getFirst().actorId());
    }

    @Test void selfHealingAndScopeValidation() {
        var self = new SkillDefinition("self", "self", 1, HEAL, 3, SELF);
        var battle = new BattleEngine(List.of(party("a", 10, 20, self), party("b", 10, 15),
            enemy("enemy", 40, 1)), n -> 0);
        assertEquals(List.of("a"), battle.skillTargets("a", "self"));
        assertThrows(IllegalArgumentException.class, () -> battle.resolve(List.of(
            Command.skill("a", "b", "self"), Command.waitTurn("b"))));
        assertThrows(IllegalArgumentException.class, () -> battle.resolve(List.of(
            Command.skill("a", null, "self"), Command.waitTurn("b"))));
        var cast = battle.resolve(List.of(Command.skill("a", "a", "self"), Command.waitTurn("b"))).actions().getFirst();
        assertEquals(3, cast.impacts().getFirst().hpDelta());
        assertEquals(-1, cast.impacts().getFirst().mpDelta());
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition("bad", "bad", 1, DAMAGE, 3, ALL_ALLIES));
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition("bad", "bad", 1, REVIVE, 3, ALL_ALLIES));
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition("bad", "bad", 1, REVIVE, 0));
        assertEquals(SINGLE_ENEMY, new SkillDefinition("old", "old", 1, DAMAGE, 3).target());
        assertEquals(SINGLE_ALLY, new SkillDefinition("old", "old", 1, HEAL, 3).target());
    }

    @Test void groupTargetsAreReevaluatedAndSealDoesNotCharge() {
        var sweep = new SkillDefinition("sweep", "sweep", 2, DAMAGE, 2, ALL_ENEMIES);
        var sealed = party("caster", 30, 10, sweep);
        sealed = new Entry(sealed.definition(), 30, 10, Set.of(Status.SEAL), sealed.skills());
        var battle = new BattleEngine(List.of(party("fast", 30, 20), sealed,
            enemy("a", 1, 1), enemy("b", 20, 2)), n -> 0);
        var round = battle.resolve(List.of(Command.attack("fast", "a"), Command.skill("caster", null, "sweep")));
        assertEquals(Outcome.SKIPPED, round.actions().get(1).outcome());
        assertEquals(10, battle.combatant("caster").mp());
        assertEquals(20, battle.combatant("b").hp());

        var other = new BattleEngine(List.of(party("fast", 30, 20), party("caster", 30, 10, sweep),
            enemy("a", 1, 1), enemy("b", 20, 2)), n -> 0);
        var cast = other.resolve(List.of(Command.attack("fast", "a"),
            Command.skill("caster", null, "sweep"))).actions().get(1);
        assertEquals(List.of("b"), cast.impacts().stream().map(TargetImpact::targetId).toList());
        assertEquals(8, other.combatant("caster").mp());
    }
}
