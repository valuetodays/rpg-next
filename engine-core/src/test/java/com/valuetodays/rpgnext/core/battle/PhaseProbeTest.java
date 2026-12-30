package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Result;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.battle.PhaseProbe.Health;
import com.valuetodays.rpgnext.core.battle.PhaseProbe.State;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhaseProbeTest {
    private static final Set<String> ENEMIES = Set.of("guard", "boss", "aide", "form");
    private static final Health DEAD = new Health(0, 100);

    private static String fixture() throws IOException {
        try (var stream = PhaseProbeTest.class.getResourceAsStream("/f23/chain.txt")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static PhaseProbe boss() throws IOException {
        var probe = new PhaseProbe("chain.txt", fixture(), ENEMIES);
        assertEquals(State.WAITING, probe.observe(true, false, Map.of("guard", DEAD)));
        assertEquals(Set.of("guard"), probe.enemies());
        assertThrows(IllegalStateException.class, probe::settle);
        assertThrows(IllegalStateException.class, () -> probe.confirm("leader"));
        probe.confirm("opening");
        assertThrows(IllegalStateException.class, () -> probe.confirm("opening"));
        return probe;
    }

    @Test
    void exactThresholdAddsThenReplacesAndSettlesOnlyOnce() throws IOException {
        var probe = boss();
        assertEquals(State.ACTIVE, probe.observe(true, false, Map.of("boss", new Health(51, 101))));
        assertEquals(State.WAITING, probe.observe(true, false, Map.of("boss", new Health(50, 100))));
        assertThrows(IllegalStateException.class, () -> probe.observe(true, false, Map.of("boss", DEAD)));
        probe.confirm("leader");
        assertEquals(Set.of("boss", "aide"), probe.enemies());
        assertThrows(IllegalArgumentException.class, () -> probe.observe(true, false, Map.of("boss", DEAD)));
        assertEquals(State.WAITING, probe.observe(true, false,
            Map.of("boss", new Health(25, 100), "aide", new Health(1, 1))));
        probe.confirm("support");
        assertEquals(Set.of("form"), probe.enemies());
        assertEquals(State.WON, probe.observe(true, false, Map.of("form", DEAD)));
        probe.settle();
        assertEquals(State.SETTLED, probe.state());
        assertThrows(IllegalStateException.class, probe::settle);
    }

    @Test
    void lethalCrossingCannotSkipRequiredStagesOrCarryDamage() throws IOException {
        var probe = boss();
        assertEquals(State.WAITING, probe.observe(true, false, Map.of("boss", DEAD)));
        probe.confirm("leader");
        assertEquals(Set.of("aide"), probe.enemies());
        assertEquals(State.WAITING, probe.observe(true, false, Map.of("aide", DEAD)));
        probe.confirm("support");
        assertEquals("final", probe.phase());
        assertEquals(State.ACTIVE, probe.observe(true, false, Map.of("form", new Health(80, 80))));
    }

    @Test
    void defeatAndEscapePreemptTransitions() throws IOException {
        for (boolean escaped : List.of(false, true)) {
            var probe = boss();
            assertEquals(escaped ? State.ESCAPED : State.LOST, probe.observe(escaped, escaped, Map.of("boss", DEAD)));
            assertThrows(IllegalStateException.class, probe::settle);
            assertThrows(IllegalStateException.class, () -> probe.confirm("leader"));
        }
    }

    @Test
    void rejectsBrokenChainsBeforeStarting() throws IOException {
        String data = fixture();
        for (String bad : List.of("", data.replace("leader", "opening"), data.replace("guard", "missing"),
                data.replace("50", "100"), data.replace("ADD boss", "ADD guard"), data.replace("aide", "boss"),
                data.replace("5 2", "-1 2"), data.replace("TEMPORARY", "UNKNOWN"), data.replace("CLEAR", "START"))) {
            var error = assertThrows(IllegalArgumentException.class, () -> new PhaseProbe("chain.txt", bad, ENEMIES));
            assertTrue(error.getMessage().startsWith("chain.txt"));
        }
    }

    private static CombatantDefinition hero() {
        return new CombatantDefinition("hero", "Hero", Side.PARTY, true, 100, 10, 10, 0, 10);
    }

    private static Entry foe(String id, int hp) {
        return Entry.full(new CombatantDefinition(id, id, Side.ENEMY, false, hp, 0, 4, 0, 1), List.of());
    }

    @Test
    void configuredRecoveryPreservesExpiryOrClearsItWithoutRevival() throws IOException {
        var probe = boss();
        var member = new BattleEngine.View(hero(), 90, 6, Set.of(Status.POISON, Status.SEAL), List.of(),
            Map.of(Status.SEAL, 4L), Map.of("up", new BattleEngine.Modifier("up", 20, 0, 0, 5)));
        var cleared = probe.recovery().apply(member);
        assertEquals(95, cleared.hp());
        assertEquals(8, cleared.mp());
        assertEquals(Set.of(Status.POISON), cleared.statuses());
        assertTrue(cleared.modifiers().isEmpty());
        assertTrue(cleared.statusExpiry().isEmpty());
        probe.observe(true, false, Map.of("boss", new Health(45, 100)));
        probe.confirm("leader");
        var kept = probe.recovery().apply(member);
        assertEquals(member.modifiers(), kept.modifiers());
        assertEquals(member.statusExpiry(), kept.statusExpiry());
        probe.observe(true, false, Map.of("boss", DEAD, "aide", DEAD));
        probe.confirm("support");
        assertTrue(probe.recovery().apply(member).statuses().isEmpty());
        var fallen = new BattleEngine.View(hero(), 0, 1, Set.of(), List.of());
        assertEquals(0, probe.recovery().apply(fallen).hp());
        var capped = new PhaseProbe.Recovery(Integer.MAX_VALUE, Integer.MAX_VALUE, PhaseProbe.Cleanse.ALL);
        assertEquals(100, capped.apply(member).hp());
        assertEquals(10, capped.apply(member).mp());
    }

    @Test
    void realVictoryDiscardsTemporaryModifierBeforeAnotherEngineCouldInheritIt() {
        var buff = new SkillDefinition("up", "Up", 2, SkillDefinition.Effect.BUFF, 0,
            SkillDefinition.Target.SELF, 3, 20, 0, 0);
        var battle = new BattleEngine(List.of(Entry.full(hero(), List.of(buff)), foe("guard", 10)), bound -> 0);
        battle.resolve(List.of(Command.skill("hero", "hero", "up")));
        assertEquals(8, battle.combatant("hero").mp());
        assertFalse(battle.combatant("hero").modifiers().isEmpty());
        var end = battle.resolve(List.of(Command.attack("hero", "guard")));
        assertEquals(Result.VICTORY, end.result());
        assertTrue(battle.combatant("hero").modifiers().isEmpty());
        assertTrue(end.actions().getFirst().after().stream().anyMatch(v -> v.modifiers().containsKey("up")));
    }

    @Test
    void executedMedicineIsNotRestockedWhenReconstructingAWave() {
        var meds = Map.of("pill", new Medicine("pill", "Pill", 10, 0, false, Attributes.ZERO));
        var party = new Entry(hero(), 50, 6, Set.of(Status.POISON), List.of());
        var first = new BattleEngine(List.of(party, foe("guard", 10)), bound -> 0,
            new Inventory(Map.of("pill", 1)), meds);
        first.resolve(List.of(Command.item("hero", "hero", "pill")));
        assertEquals(Result.VICTORY, first.resolve(List.of(Command.attack("hero", "guard"))).result());
        var view = first.combatant("hero");
        var second = new BattleEngine(List.of(new Entry(hero(), view.hp(), view.mp(), view.statuses(), List.of()),
            foe("boss", 20)), bound -> 0, first.bag(), meds);
        assertEquals(Set.of(Status.POISON), second.combatant("hero").statuses());
        assertEquals(0, second.bag().count("pill"));
        assertThrows(IllegalArgumentException.class, () -> second.resolve(List.of(Command.item("hero", "hero", "pill"))));
        assertEquals(0, second.round());
    }

    private record Sample(int rounds, int hp) {}

    private static Sample simulate(int... waves) {
        int hp = 100;
        int rounds = 0;
        for (int size : waves) {
            var party = new Entry(hero(), hp, 10, Set.of(), List.of());
            var engine = new BattleEngine(List.of(party, foe("enemy", size)), bound -> 0);
            while (engine.result() == Result.ONGOING && engine.round() < 20) {
                engine.resolve(List.of(Command.attack("hero", "enemy")));
            }
            assertEquals(Result.VICTORY, engine.result());
            hp = engine.combatant("hero").hp();
            rounds += engine.round();
        }
        return new Sample(rounds, hp);
    }

    @Test
    void sameTotalHpCanChangeRetaliationCountEvenWithMoreRounds() {
        int safer = 0;
        int longer = 0;
        for (int split = 1; split < 60; split++) {
            var single = simulate(60);
            var waves = simulate(split, 60 - split);
            assertEquals(new Sample(6, 80), single);
            if (waves.hp() > single.hp()) {
                safer++;
            }
            if (waves.rounds() > single.rounds()) {
                longer++;
            }
        }
        assertEquals(5, safer);
        assertEquals(54, longer);
        System.out.println("F23 M0 totalHP=60 splits=59 safer=" + safer + " longer=" + longer);
    }
}
