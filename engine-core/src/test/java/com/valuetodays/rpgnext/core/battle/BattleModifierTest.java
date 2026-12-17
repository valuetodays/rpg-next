package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.character.Attributes;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.*;
import static com.valuetodays.rpgnext.core.battle.SkillDefinition.Target.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleModifierTest {
    private static Entry party(String id, int speed, SkillDefinition... skills) {
        return Entry.full(new CombatantDefinition(id, id, PARTY, true, 100, 100, 10, 2, speed), List.of(skills));
    }

    private static Entry enemy(String id, int hp, int speed) {
        return Entry.full(new CombatantDefinition(id, id, ENEMY, false, hp, 0, 1, 0, speed), List.of());
    }

    @Test void timedSleepRefreshExpiresAndPoisonRemains() {
        var sleep = new SkillDefinition("sleep", "Sleep", 1, SLEEP, 0, SINGLE_ENEMY, 1, 0, 0, 0);
        var e = enemy("z", 100, 1);
        e = new Entry(e.definition(), 100, 0, Set.of(Status.POISON), List.of());
        var b = new BattleEngine(List.of(party("hero", 10, sleep), e), n -> 0);
        var first = b.resolve(List.of(Command.skill("hero", "z", "sleep")));
        assertEquals(List.of(Outcome.SKILL, Outcome.SKIPPED, Outcome.POISON),
            first.actions().stream().map(ActionRecord::outcome).toList());
        assertEquals(2L, b.combatant("z").statusExpiry().get(Status.SLEEP).longValue());
        assertEquals(75, b.combatant("z").hp());
        b.resolve(List.of(Command.skill("hero", "z", "sleep")));
        assertEquals(3L, b.combatant("z").statusExpiry().get(Status.SLEEP).longValue());
        var third = b.resolve(List.of(Command.waitTurn("hero")));
        assertEquals(Outcome.STATUS_EXPIRED, third.actions().getLast().outcome());
        assertEquals(Set.of(Status.POISON), b.combatant("z").statuses());
        assertTrue(b.combatant("z").statusExpiry().isEmpty());
        var fourth = b.resolve(List.of(Command.waitTurn("hero")));
        assertTrue(fourth.actions().stream().anyMatch(x -> x.actorId().equals("z") && x.outcome() == Outcome.ATTACK));
    }

    @Test void cleanseRemovesFourStatusesAndDoesNotRestoreMp() {
        var cleanse = new SkillDefinition("cleanse", "Cleanse", 2, CLEANSE, 0, SINGLE_ALLY);
        var a = party("ally", 1);
        a = new Entry(a.definition(), 80, 50, Set.of(Status.POISON, Status.SLEEP, Status.SEAL, Status.CONFUSE), List.of());
        var b = new BattleEngine(List.of(party("caster", 10, cleanse), a, enemy("z", 100, 0)), n -> 0);
        var round = b.resolve(List.of(Command.skill("caster", "ally", "cleanse"), Command.waitTurn("ally")));
        var impact = round.actions().getFirst().impacts().getFirst();
        assertEquals(Set.of(Status.POISON, Status.SLEEP, Status.SEAL, Status.CONFUSE), impact.statusesRemoved());
        assertEquals(0, impact.hpDelta());
        assertEquals(0, impact.mpDelta());
        assertEquals(50, b.combatant("ally").mp());
        assertEquals(98, b.combatant("caster").mp());
        assertTrue(b.combatant("ally").statuses().isEmpty());
        assertEquals(Outcome.WAIT, round.actions().get(1).outcome());
    }

    @Test void distinctBuffsAddOnBaseSameSkillRefreshesAndEffectsExpire() {
        var strong = new SkillDefinition("strong", "Strong", 1, BUFF, 0, SINGLE_ALLY, 2, 50, 0, 0);
        var extra = new SkillDefinition("extra", "Extra", 1, BUFF, 0, SINGLE_ALLY, 1, 20, 0, 0);
        var base = new Attributes(100, 100, 10, 2, 5);
        var equipped = new Entry(new CombatantDefinition("ally", "Ally", PARTY, true, 100, 100, 15, 2, 5),
            100, 100, Set.of(), List.of(), base);
        var b = new BattleEngine(List.of(party("caster", 20, strong, extra), equipped, enemy("z", 1000, 0)), n -> 0);
        var first = b.resolve(List.of(Command.skill("caster", "ally", "strong"), Command.attack("ally", "z")));
        assertEquals(20, b.combatant("ally").definition().attack()); // 10*1.5+5, not 15*1.5
        assertEquals(20, first.actions().get(1).amount());
        b.resolve(List.of(Command.skill("caster", "ally", "extra"), Command.waitTurn("ally")));
        assertEquals(22, b.combatant("ally").definition().attack());
        assertEquals(2, b.combatant("ally").modifiers().size());
        b.resolve(List.of(Command.skill("caster", "ally", "strong"), Command.waitTurn("ally")));
        assertEquals(20, b.combatant("ally").definition().attack());
        assertEquals(1, b.combatant("ally").modifiers().size());
        assertEquals(5L, b.combatant("ally").modifiers().get("strong").expiresAfterRound());
        b.resolve(List.of(Command.waitTurn("caster"), Command.waitTurn("ally")));
        var last = b.resolve(List.of(Command.waitTurn("caster"), Command.waitTurn("ally")));
        assertEquals(Outcome.STATUS_EXPIRED, last.actions().getLast().outcome());
        assertEquals(15, b.combatant("ally").definition().attack());
        assertTrue(b.combatant("ally").modifiers().isEmpty());
    }

    @Test void speedChangesOnlyNextRoundAndDebuffCanReduceToZero() {
        var fast = new SkillDefinition("fast", "Fast", 1, BUFF, 0, SINGLE_ALLY, 2, 0, 0, 100);
        var weaken = new SkillDefinition("weak", "Weak", 1, DEBUFF, 0, SINGLE_ENEMY, 2, -100, -100, -100);
        var b = new BattleEngine(List.of(party("caster", 10, fast, weaken), party("ally", 6),
            enemy("z", 100, 8)), n -> 0);
        var first = b.resolve(List.of(Command.skill("caster", "ally", "fast"), Command.waitTurn("ally")));
        assertEquals(List.of("caster", "z", "ally"), first.actions().stream().map(ActionRecord::actorId).toList());
        var second = b.resolve(List.of(Command.skill("caster", "z", "weak"), Command.waitTurn("ally")));
        assertEquals(List.of("ally", "caster", "z"), second.actions().stream().map(ActionRecord::actorId).toList());
        assertEquals(0, b.combatant("z").definition().attack());
        assertEquals(0, b.combatant("z").definition().speed());
        assertEquals(1, second.actions().getLast().amount()); // damage minimum unchanged
    }

    @Test void victoryRestoresBaselineAndInvalidModifiersRejected() {
        var buff = new SkillDefinition("buff", "Buff", 1, BUFF, 0, SINGLE_ALLY, 3, 100, 0, 0);
        var b = new BattleEngine(List.of(party("caster", 20, buff), party("ally", 10),
            enemy("z", 15, 0)), n -> 0);
        var round = b.resolve(List.of(Command.skill("caster", "ally", "buff"), Command.attack("ally", "z")));
        assertEquals(Result.VICTORY, round.result());
        assertEquals(20, round.actions().getFirst().after().stream()
            .filter(v -> v.definition().id().equals("ally")).findFirst().orElseThrow().definition().attack());
        assertEquals(10, b.combatant("ally").definition().attack());
        assertTrue(b.combatant("ally").modifiers().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition("x", "X", 1, BUFF, 0,
            SINGLE_ALLY, 0, 50, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition("x", "X", 1, DEBUFF, 0,
            SINGLE_ENEMY, 1, 10, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition("x", "X", 1, POISON, 0,
            SINGLE_ENEMY, 1, 0, 0, 0));
    }

    @Test void extremePositiveModifierClampsWithoutOverflow() {
        var buff = new SkillDefinition("buff", "Buff", 0, BUFF, 0, SELF, 1, 100, 0, 0);
        var hero = Entry.full(new CombatantDefinition("hero", "Hero", PARTY, true, 100, 10,
            Integer.MAX_VALUE, 0, 10), List.of(buff));
        var b = new BattleEngine(List.of(hero, enemy("z", 100, 1)), n -> 0);
        b.resolve(List.of(Command.skill("hero", "hero", "buff")));
        assertEquals(Integer.MAX_VALUE, b.combatant("hero").definition().attack());
    }
}
