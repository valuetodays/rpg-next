package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static com.valuetodays.rpgnext.gdx.BattleSimulation.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleSimulationTest {
    private static Entry entry(String id, CombatantDefinition.Side side, boolean controlled,
                               int hp, int attack, int speed, int mp, Set<Status> statuses,
                               List<SkillDefinition> skills) {
        return new Entry(new CombatantDefinition(id, id, side, controlled, 40, 10, attack, 0, speed),
            hp, mp, statuses, skills);
    }

    private static Entry hero(int hp, int attack, Set<Status> statuses) {
        return entry("a", PARTY, true, hp, attack, 20, 3, statuses, List.of());
    }

    private static Entry enemy(int hp, int attack, int speed) {
        return entry("z", ENEMY, false, hp, attack, speed, 0, Set.of(), List.of());
    }

    private static Scenario scenario(int chance, Entry... entries) {
        return new Scenario("fixture", List.of(entries), Inventory.empty(), Map.of(), chance);
    }

    private static View view(List<View> views, String id) {
        return views.stream().filter(v -> v.definition().id().equals(id)).findFirst().orElseThrow();
    }

    @Test void sameSeedReplaysEveryCommandAndActionAndOtherSeedChangesActualBranch() {
        var scenario = scenario(50, hero(40, 1, Set.of()), enemy(40, 1, 1));
        var first = run(scenario, Policy.ESCAPE_PROBE_V1, 0, 1);
        assertEquals(first, run(scenario, Policy.ESCAPE_PROBE_V1, 0, 1));
        assertEquals(End.TIMEOUT, first.end());
        assertEquals(Result.ONGOING, first.engineResult());
        assertEquals(Outcome.ESCAPE_FAILED, first.turns().getFirst().result().actions().getFirst().outcome());
        var second = run(scenario, Policy.ESCAPE_PROBE_V1, 2, 1);
        assertEquals(End.ESCAPED, second.end());
        assertEquals(Outcome.ESCAPE_SUCCEEDED, second.turns().getFirst().result().actions().getFirst().outcome());
        assertEquals(40, view(second.terminal(), "a").hp());
        assertEquals(first, run(scenario, Policy.ESCAPE_PROBE_V1, 0, 1));
        System.out.println("F15_SIM_SEED fixture seed=0 " + first.end() + " seed=2 " + second.end());
    }

    @Test void lastAllowedRoundVictoryAndDefeatRemainRealEngineResults() {
        var win = run(scenario(0, hero(30, 40, Set.of()), enemy(20, 1, 1)), Policy.BASIC_V1, 7, 1);
        assertEquals(End.VICTORY, win.end());
        assertEquals(Result.VICTORY, win.engineResult());
        assertEquals(1, win.rounds());
        assertEquals(30, view(win.terminal(), "a").hp());
        assertEquals(0, view(win.terminal(), "z").hp());
        var loss = run(scenario(0, hero(3, 1, Set.of()), enemy(40, 40, 30)), Policy.BASIC_V1, 7, 1);
        assertEquals(End.DEFEAT, loss.end());
        assertEquals(Result.DEFEAT, loss.engineResult());
        assertEquals(1, loss.fallenParty());
        assertEquals(0, view(loss.terminal(), "a").hp());
    }

    @Test void timeoutIsNotDefeatAndForbiddenEscapeUsesLegalFallback() {
        var fixture = scenario(0, hero(40, 1, Set.of()), enemy(40, 1, 1));
        var report = run(fixture, Policy.ESCAPE_PROBE_V1, 0, 3);
        assertEquals(3, report.rounds());
        assertEquals(End.TIMEOUT, report.end());
        assertEquals(Result.ONGOING, report.engineResult());
        assertEquals(List.of(1, 2, 3), report.turns().stream().map(t -> t.result().round()).toList());
        assertTrue(report.turns().stream().allMatch(t -> t.commands().equals(List.of(Command.attack("a", "z")))));
        assertEquals(0, report.fallenParty());
        var escaped = run(scenario(100, hero(40, 1, Set.of()), enemy(40, 1, 1)), Policy.ESCAPE_PROBE_V1, 0, 3);
        assertEquals(1, escaped.rounds());
        assertEquals(End.ESCAPED, escaped.end());
    }

    @Test void medicineReservationAndNonFullStateAreRealAndInputsRemainUnchanged() {
        var herb = new Medicine("herb", "Herb", 10, 4, true, Attributes.ZERO);
        var bag = new Inventory(Map.of("herb", 1));
        var actors = new ArrayList<>(List.of(hero(20, 1, Set.of(Status.POISON)),
            entry("b", PARTY, true, 20, 1, 10, 1, Set.of(), List.of()), enemy(40, 1, 1)));
        var medicines = new HashMap<>(Map.of("herb", herb));
        var fixture = new Scenario("medicine", actors, bag, medicines, 0);
        actors.clear();
        medicines.clear();
        var report = run(fixture, Policy.ITEM_PROBE_V1, 20, 1);
        assertEquals(List.of(Command.item("a", "a", "herb"), Command.attack("b", "z")),
            report.turns().getFirst().commands());
        assertEquals(20, view(report.initial(), "a").hp());
        assertEquals(3, view(report.initial(), "a").mp());
        assertEquals(7, view(report.terminal(), "a").mp());
        assertFalse(view(report.terminal(), "a").statuses().contains(Status.POISON));
        assertEquals(Map.of("herb", 1), report.consumed());
        assertEquals(0, report.terminalBag().count("herb"));
        assertEquals(1, fixture.bag().count("herb"));
        assertEquals(report, run(fixture, Policy.ITEM_PROBE_V1, 20, 1));
        assertThrows(UnsupportedOperationException.class, () -> report.turns().clear());
        assertThrows(UnsupportedOperationException.class, () -> fixture.entries().clear());
        var sleeping = new Scenario("sleep", List.of(hero(20, 1, Set.of(Status.SLEEP)), enemy(40, 1, 1)),
            bag, Map.of("herb", herb), 0);
        var skipped = run(sleeping, Policy.ITEM_PROBE_V1, 20, 1);
        assertTrue(skipped.consumed().isEmpty());
        assertEquals(Outcome.SKIPPED, skipped.turns().getFirst().result().actions().getFirst().outcome());
    }

    @Test void skillCostAndSealUseOnlyAvailableOptions() {
        var skill = new SkillDefinition("strike", "Strike", 3, SkillDefinition.Effect.DAMAGE, 2);
        var target = enemy(40, 1, 1);
        var normal = entry("a", PARTY, true, 30, 1, 20, 3, Set.of(), List.of(skill));
        var report = run(scenario(0, normal, target), Policy.SKILL_PROBE_V1, 0, 2);
        assertEquals(Kind.SKILL, report.turns().getFirst().commands().getFirst().kind());
        assertEquals(Kind.ATTACK, report.turns().getLast().commands().getFirst().kind());
        assertEquals(0, view(report.terminal(), "a").mp());
        var sealed = entry("a", PARTY, true, 30, 1, 20, 3, Set.of(Status.SEAL), List.of(skill));
        var noCast = run(scenario(0, sealed, target), Policy.SKILL_PROBE_V1, 0, 1);
        assertEquals(Kind.ATTACK, noCast.turns().getFirst().commands().getFirst().kind());
        assertEquals(3, view(noCast.terminal(), "a").mp());
    }

    @Test void tacticalUsesRecoveryOnlyWhenUsefulAndRespectsSharedReservationAndSeal() {
        var herb = new Medicine("herb", "Herb", 10, 0, true, Attributes.ZERO);
        var strike = new SkillDefinition("strike", "Strike", 3, SkillDefinition.Effect.DAMAGE, 2);
        var a = entry("a", PARTY, true, 20, 1, 20, 3, Set.of(), List.of(strike));
        var b = entry("b", PARTY, true, 40, 1, 10, 3, Set.of(), List.of(strike));
        var fixture = new Scenario("tactical-recovery", List.of(a, b, enemy(40, 1, 1)),
            new Inventory(Map.of("herb", 2)), Map.of("herb", herb), 0);
        var report = run(fixture, Policy.TACTICAL_V1, 20, 1);
        assertEquals(List.of(Command.item("a", "a", "herb"), Command.skill("b", "z", "strike")),
            report.turns().getFirst().commands());
        assertEquals(Map.of("herb", 1), report.consumed());
        assertEquals(2, fixture.bag().count("herb"));
        assertEquals(report, run(fixture, Policy.TACTICAL_V1, 20, 1));
        var basic = run(fixture, Policy.BASIC_V1, 20, 1);
        assertEquals(report.initial(), basic.initial());
        assertTrue(basic.consumed().isEmpty());
        var sealed = entry("a", PARTY, true, 40, 1, 20, 3, Set.of(Status.SEAL), List.of(strike));
        var fallback = new Scenario("sealed", List.of(sealed, enemy(40, 1, 1)),
            fixture.bag(), fixture.medicines(), 0);
        var sealedReport = run(fallback, Policy.TACTICAL_V1, 20, 1);
        assertEquals(List.of(Command.attack("a", "z")), sealedReport.turns().getFirst().commands());
        assertTrue(sealedReport.consumed().isEmpty());
        var healthy = entry("a", PARTY, true, 40, 1, 20, 3, Set.of(), List.of(strike));
        var healthyReport = run(new Scenario("healthy", List.of(healthy, enemy(40, 1, 1)),
            fixture.bag(), fixture.medicines(), 0), Policy.TACTICAL_V1, 20, 2);
        assertEquals(Kind.SKILL, healthyReport.turns().getFirst().commands().getFirst().kind());
        assertEquals(Kind.ATTACK, healthyReport.turns().getLast().commands().getFirst().kind());
        assertTrue(healthyReport.consumed().isEmpty());
    }

    @Test void tacticalRevivesCleansesAndDoesNotPlanRedundantGroupHealing() {
        var revive = new SkillDefinition("revive", "Revive", 3, SkillDefinition.Effect.REVIVE, 12);
        var heal = new SkillDefinition("heal", "Heal", 2, SkillDefinition.Effect.HEAL, 10,
            SkillDefinition.Target.ALL_ALLIES);
        var cleanse = new SkillDefinition("cleanse", "Cleanse", 2, SkillDefinition.Effect.CLEANSE, 0);
        var z = enemy(40, 1, 1);
        var a = entry("a", PARTY, true, 20, 1, 20, 3, Set.of(), List.of(heal, revive));
        var fallen = entry("b", PARTY, true, 0, 1, 10, 3, Set.of(), List.of());
        var revived = run(scenario(0, a, fallen, z), Policy.TACTICAL_V1, 0, 1);
        assertEquals(List.of(Command.skill("a", "b", "revive")), revived.turns().getFirst().commands());
        assertTrue(view(revived.terminal(), "b").hp() > 0);
        var b = entry("b", PARTY, true, 20, 1, 10, 3, Set.of(), List.of(heal));
        var healed = run(scenario(0, a, b, z), Policy.TACTICAL_V1, 0, 1);
        assertEquals(List.of(Command.skill("a", null, "heal"), Command.attack("b", "z")),
            healed.turns().getFirst().commands());
        var poisoned = entry("a", PARTY, true, 40, 1, 20, 3, Set.of(Status.POISON), List.of(cleanse));
        var cleaned = run(scenario(0, poisoned, z), Policy.TACTICAL_V1, 0, 1);
        assertEquals(List.of(Command.skill("a", "a", "cleanse")), cleaned.turns().getFirst().commands());
        assertFalse(view(cleaned.terminal(), "a").statuses().contains(Status.POISON));
    }

    @Test void noPlayerCommandStillResolvesAiAndDeadMembersAreNotAsked() {
        var ai = entry("a", PARTY, false, 30, 40, 20, 0, Set.of(), List.of());
        var fallen = entry("b", PARTY, true, 0, 40, 20, 0, Set.of(), List.of());
        var report = run(scenario(0, ai, fallen, enemy(20, 1, 1)), Policy.BASIC_V1, 0, 1);
        assertEquals(End.VICTORY, report.end());
        assertEquals(List.of(), report.turns().getFirst().commands());
        assertEquals(1, report.fallenParty());
    }

    @Test void invalidScenarioOrBoundsFailInsteadOfCreatingBattleSamples() {
        var fixture = scenario(0, hero(40, 1, Set.of()), enemy(40, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> run(fixture, Policy.BASIC_V1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> run(fixture, Policy.BASIC_V1, 0, MAX_ROUNDS + 1));
        assertThrows(IllegalArgumentException.class, () -> run(scenario(0, hero(40, 1, Set.of())), Policy.BASIC_V1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> run(scenario(0, hero(40, 1, Set.of()),
            hero(20, 1, Set.of()), enemy(40, 1, 1)), Policy.BASIC_V1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> scenario(-1, hero(40, 1, Set.of())));
    }
}
