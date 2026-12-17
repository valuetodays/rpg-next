package com.valuetodays.rpgnext.core.battle;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.*;
import static com.valuetodays.rpgnext.core.battle.SkillDefinition.Target.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleAiTest {
    private static Entry party(String id, int hp, int speed) {
        return Entry.full(new CombatantDefinition(id, id, PARTY, true, hp, 10, 5, 0, speed), List.of());
    }

    private static Entry enemy(String id, int mp, AiTarget strategy, SkillDefinition... skills) {
        return Entry.full(new CombatantDefinition(id, id, ENEMY, false, 100, mp, 5, 0, 20),
            List.of(skills), strategy);
    }

    @Test void randomTargetCanSelectEitherLivingOpponent() {
        var next = new AtomicInteger();
        var b = new BattleEngine(List.of(party("a", 100, 5), party("b", 100, 5),
            enemy("z", 0, AiTarget.RANDOM)), bound -> next.getAndIncrement() % bound);
        var first = b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b")));
        var second = b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b")));
        assertEquals("a", first.actions().getFirst().targetId());
        assertEquals("b", second.actions().getFirst().targetId());
        assertEquals(95, b.combatant("a").hp());
        assertEquals(95, b.combatant("b").hp());
    }

    @Test void lowestHpFirstAndDeadExclusionAreExplicit() {
        var b = new BattleEngine(List.of(party("a", 100, 5), party("b", 20, 5),
            enemy("z", 0, AiTarget.LOWEST_HP)), n -> { throw new AssertionError("No random needed"); });
        assertEquals("b", b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b")))
            .actions().getFirst().targetId());
        var a = party("a", 100, 5);
        var dead = new Entry(a.definition(), 0, 0, Set.of(), List.of());
        var other = new BattleEngine(List.of(dead, party("b", 100, 5),
            enemy("z", 0, AiTarget.FIRST)), n -> 0);
        assertEquals("b", other.resolve(List.of(Command.waitTurn("b"))).actions().getFirst().targetId());
    }

    @Test void groupSkillCostsOnceThenAiFallsBackToAttack() {
        var sweep = new SkillDefinition("sweep", "Sweep", 3, DAMAGE, 3, ALL_ENEMIES);
        var b = new BattleEngine(List.of(party("a", 100, 5), party("b", 100, 5),
            enemy("z", 3, AiTarget.FIRST, sweep)), n -> 0);
        var cast = b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b"))).actions().getFirst();
        assertEquals("sweep", cast.skillId());
        assertEquals(List.of("a", "b"), cast.impacts().stream().map(TargetImpact::targetId).toList());
        assertEquals(0, b.combatant("z").mp());
        var next = b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b"))).actions().getFirst();
        assertEquals(Outcome.ATTACK, next.outcome());
        assertEquals("a", next.targetId());
    }

    @Test void priorityListHealsInjuredFriendThenBuffsThenAttacks() {
        var heal = new SkillDefinition("heal", "Heal", 2, HEAL, 30, SINGLE_ALLY);
        var buff = new SkillDefinition("buff", "Buff", 2, BUFF, 0, SELF, 3, 50, 0, 0);
        var attack = new SkillDefinition("hit", "Hit", 2, DAMAGE, 2);
        var injured = enemy("ally", 0, AiTarget.FIRST);
        injured = new Entry(injured.definition(), 30, 0, Set.of(), List.of());
        var b = new BattleEngine(List.of(party("hero", 100, 5), injured,
            enemy("caster", 6, AiTarget.FIRST, heal, buff, attack)), n -> 0);
        var first = b.resolve(List.of(Command.waitTurn("hero"))).actions().stream()
            .filter(x -> x.actorId().equals("caster")).findFirst().orElseThrow();
        assertEquals("heal", first.skillId());
        assertEquals("ally", first.targetId());
        assertEquals(60, b.combatant("ally").hp());
        var second = b.resolve(List.of(Command.waitTurn("hero"))).actions().stream()
            .filter(x -> x.actorId().equals("caster")).findFirst().orElseThrow();
        assertEquals("buff", second.skillId());
        var third = b.resolve(List.of(Command.waitTurn("hero"))).actions().stream()
            .filter(x -> x.actorId().equals("caster")).findFirst().orElseThrow();
        assertEquals("hit", third.skillId());
        assertEquals(0, b.combatant("caster").mp());
    }

    @Test void debuffAlreadyPresentIsNotRepeatedAndSealFallsBack() {
        var weak = new SkillDefinition("weak", "Weak", 2, DEBUFF, 0, SINGLE_ENEMY, 3, -20, 0, 0);
        var b = new BattleEngine(List.of(party("hero", 100, 5),
            enemy("z", 10, AiTarget.FIRST, weak)), n -> 0);
        assertEquals("weak", b.resolve(List.of(Command.waitTurn("hero"))).actions().getFirst().skillId());
        assertEquals(Outcome.ATTACK, b.resolve(List.of(Command.waitTurn("hero"))).actions().getFirst().outcome());
        assertEquals(8, b.combatant("z").mp());
        var z = enemy("z", 10, AiTarget.FIRST, weak);
        var sealed = new Entry(z.definition(), 100, 10, Set.of(Status.SEAL), z.skills());
        var other = new BattleEngine(List.of(party("hero", 100, 5), sealed), n -> 0);
        assertEquals(Outcome.ATTACK, other.resolve(List.of(Command.waitTurn("hero"))).actions().getFirst().outcome());
        assertEquals(10, other.combatant("z").mp());
    }

    @Test void invalidAiChoiceRejectsBeforeAnyRoundMutation() {
        var b = new BattleEngine(List.of(party("a", 100, 5), party("b", 100, 5),
            enemy("z", 0, AiTarget.RANDOM)), n -> n);
        var initial = b.combatants();
        assertThrows(IllegalStateException.class, () ->
            b.resolve(List.of(Command.waitTurn("a"), Command.waitTurn("b"))));
        assertEquals(initial, b.combatants());
        assertEquals(0, b.round());
    }
}
