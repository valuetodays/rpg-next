package com.valuetodays.rpgnext.core.battle;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleEngineTest {
    private static Entry party(String id, int hp, int attack, int speed, SkillDefinition... skills) {
        return Entry.full(new CombatantDefinition(id, id, PARTY, true, hp, 10, attack, 0, speed), List.of(skills));
    }
    private static Entry enemy(String id, int hp, int attack, int speed) {
        return Entry.full(new CombatantDefinition(id, id, ENEMY, false, hp, 0, attack, 0, speed), List.of());
    }

    @Test void unifiedSpeedOrderAndDeadActorCannotAct() {
        var b = new BattleEngine(List.of(party("hero", 30, 10, 10), party("ally", 30, 4, 3),
            enemy("fast", 5, 3, 20), enemy("slow", 5, 99, 1)), n -> 0);
        var r = b.resolve(List.of(Command.attack("hero", "slow"), Command.attack("ally", "fast")));
        assertEquals(List.of("fast", "hero", "ally", "slow"), r.actions().stream().map(ActionRecord::actorId).toList());
        assertEquals(Outcome.SKIPPED, r.actions().getLast().outcome());
        assertEquals(0, b.combatant("slow").hp());
        assertEquals(27, b.combatant("ally").hp());
        assertEquals(Result.ONGOING, b.result());
        var next = b.resolve(List.of(Command.attack("hero", "fast"), Command.waitTurn("ally")));
        assertEquals(Result.VICTORY, next.result());
        assertThrows(IllegalStateException.class, () -> b.resolve(List.of()));
    }

    @Test void wholeBatchValidationIsAtomicAndTieBreakIsStable() {
        var b = new BattleEngine(List.of(party("b", 20, 2, 5), party("a", 20, 2, 5),
            enemy("z", 40, 1, 5)), n -> 0);
        var before = b.combatants();
        assertThrows(IllegalArgumentException.class, () -> b.resolve(List.of(Command.attack("a", "z"))));
        assertThrows(IllegalArgumentException.class, () -> b.resolve(List.of(Command.attack("a", "z"), Command.attack("a", "z"))));
        assertThrows(IllegalArgumentException.class, () -> b.resolve(List.of(Command.attack("a", "b"), Command.attack("b", "z"))));
        assertEquals(before, b.combatants());
        assertEquals(0, b.round());
        var r = b.resolve(List.of(Command.attack("b", "z"), Command.attack("a", "z")));
        assertEquals(List.of("a", "b", "z"), r.actions().stream().map(ActionRecord::actorId).toList());
    }

    @Test void sleepAppliedBeforeActionSkipsAndPoisonTicksOnOpportunityWithoutKilling() {
        var sleep = new SkillDefinition("sleep", "sleep", 2, SkillDefinition.Effect.SLEEP, 0);
        var poisoned = enemy("enemy", 5, 99, 1);
        poisoned = new Entry(poisoned.definition(), 2, 0, Set.of(Status.POISON), List.of());
        var b = new BattleEngine(List.of(party("hero", 20, 1, 10, sleep), poisoned), n -> 0);
        var r = b.resolve(List.of(Command.skill("hero", "enemy", "sleep")));
        assertEquals(8, b.combatant("hero").mp());
        assertEquals(20, b.combatant("hero").hp());
        assertEquals(1, b.combatant("enemy").hp());
        assertEquals(List.of(Outcome.SKILL, Outcome.SKIPPED, Outcome.POISON),
            r.actions().stream().map(ActionRecord::outcome).toList());
        b.resolve(List.of(Command.waitTurn("hero")));
        assertEquals(1, b.combatant("enemy").hp());
        b.resolve(List.of(Command.attack("hero", "enemy")));
        assertEquals(Result.VICTORY, b.result());
        assertEquals(Set.of(Status.POISON), b.combatant("enemy").statuses());
    }

    @Test void sealBlocksAlreadySelectedSkillAndDoesNotSpendMp() {
        var seal = new SkillDefinition("seal", "seal", 1, SkillDefinition.Effect.SEAL, 0);
        var damage = new SkillDefinition("hit", "hit", 3, SkillDefinition.Effect.DAMAGE, 10);
        var sealed = party("slow", 30, 5, 1, damage);
        sealed = new Entry(sealed.definition(), 30, 10, Set.of(Status.SEAL), sealed.skills());
        var b = new BattleEngine(List.of(party("fast", 20, 5, 10, seal), sealed,
            enemy("enemy", 50, 1, 0)), n -> 0);
        var r = b.resolve(List.of(Command.skill("fast", "enemy", "seal"), Command.skill("slow", "enemy", "hit")));
        assertEquals(Outcome.SKIPPED, r.actions().get(1).outcome());
        assertEquals(10, b.combatant("slow").mp());
        assertEquals(50, b.combatant("enemy").hp());
    }

    @Test void confusionCanAttackSelfAndDefeatEndsRound() {
        var hero = party("a", 5, 20, 20);
        hero = new Entry(hero.definition(), 5, 10, Set.of(Status.CONFUSE), List.of());
        var b = new BattleEngine(List.of(hero, enemy("z", 10, 20, 1)), n -> 0);
        var r = b.resolve(List.of(Command.attack("a", "z")));
        assertEquals(Result.DEFEAT, r.result());
        assertEquals(1, r.actions().size());
        assertEquals("a", r.actions().getFirst().targetId());
        assertEquals(0, b.combatant("a").hp());
    }

    @Test void healCapsHpDefendReducesDamageAndSkillCostsMp() {
        var heal = new SkillDefinition("heal", "heal", 2, SkillDefinition.Effect.HEAL, 100);
        var hero = party("a", 20, 5, 10, heal);
        hero = new Entry(hero.definition(), 3, 10, Set.of(), hero.skills());
        var b = new BattleEngine(List.of(hero, party("b", 20, 5, 8), enemy("z", 80, 10, 1)), n -> 0);
        b.resolve(List.of(Command.skill("a", "a", "heal"), Command.defend("b")));
        assertEquals(10, b.combatant("a").hp());
        assertEquals(8, b.combatant("a").mp());
        b.resolve(List.of(Command.defend("a"), Command.waitTurn("b")));
        assertEquals(5, b.combatant("a").hp());
        b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b")));
        assertEquals(Result.ONGOING, b.result());
        assertEquals(0, b.combatant("a").hp());
    }
}
