package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome;
import com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Policy;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Scenario;
import com.valuetodays.rpgnext.gdx.DamageStressTest.Gear;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Paired synthetic encounters. No edits to skill definitions, routes or production policies. */
class PartyTempoTest {
    private enum Party { SOLO, DUO, TRIO }
    private enum Budget { OFF, BELOW, ONE, FULL }

    private static boolean healer(Entry actor) {
        return actor.skills().stream().anyMatch(s -> s.effect() == Effect.HEAL);
    }

    private static Entry support(Entry actor, Budget budget) {
        var heal = actor.skills().stream().filter(s -> s.effect() == Effect.HEAL).findFirst().orElseThrow();
        assertEquals("heal", heal.id());
        assertEquals(4, heal.mpCost());
        assertTrue(actor.mp() > heal.mpCost());
        int mp = switch (budget) {
            case OFF, FULL -> actor.mp();
            case BELOW -> heal.mpCost() - 1;
            case ONE -> heal.mpCost();
        };
        var skills = actor.skills().stream().filter(s -> budget != Budget.OFF || s.effect() != Effect.HEAL).toList();
        return new Entry(actor.definition(), actor.hp(), mp, actor.statuses(), skills,
            actor.baseAttributes(), actor.fixedAttributes(), actor.equipmentPercent(), actor.aiTarget());
    }

    private static String measure(Scenario scenario, Policy policy, int seed, Budget budget) {
        var report = BattleSimulation.run(scenario, policy, seed, 128);
        assertEquals(report, BattleSimulation.run(scenario, policy, seed, 128));
        var actors = scenario.entries().subList(0, scenario.entries().size() - 1);
        int spent = 0, fallen = 0, hp = 0;
        for (var actor : actors) {
            var end = report.terminal().stream().filter(v -> v.definition().id().equals(actor.definition().id()))
                .findFirst().orElseThrow();
            spent += actor.mp() - end.mp();
            hp += end.hp();
            if (end.hp() == 0) {
                fallen++;
            }
        }
        int casts = 0, restored = 0, cost = 0;
        long planned = report.turns().stream().flatMap(t -> t.commands().stream())
            .filter(c -> "heal".equals(c.skillId())).count();
        for (var turn : report.turns()) {
            for (var action : turn.result().actions()) {
                if (action.outcome() != Outcome.SKILL) {
                    continue;
                }
                var caster = actors.stream().filter(a -> a.definition().id().equals(action.actorId()))
                    .findFirst().orElseThrow();
                var skill = caster.skills().stream().filter(s -> s.id().equals(action.skillId()))
                    .findFirst().orElseThrow();
                cost += skill.mpCost();
                if (skill.effect() == Effect.HEAL) {
                    casts++;
                    for (var impact : action.impacts()) {
                        assertTrue(impact.hpDelta() >= 0 && impact.hpDelta() <= skill.power());
                        restored += impact.hpDelta();
                    }
                }
            }
        }
        assertEquals(cost, spent);
        assertTrue(casts <= planned);
        if (budget == Budget.OFF || budget == Budget.BELOW || policy == Policy.BASIC_V1) {
            assertEquals(0, planned);
        }
        if (budget == Budget.ONE) {
            assertTrue(casts <= 1);
        }
        return report.end() + "," + report.rounds() + "," + fallen + "," + hp + "," + spent + ","
            + planned + "," + casts + "," + restored;
    }

    @Test void comparePartySizeAndHealingAtTheActualMpBoundary() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var battle = bundle.base().battle();
        var enemy = battle.encounter("boss").enemies().getFirst();
        assertTrue(enemy.skills().isEmpty());
        var allies = battle.companions().stream()
            .map(c -> CharacterState.start(c.growth(), c.startingLevel()).restoredAtCamp().battleEntry()).toList();
        var medic = allies.stream().filter(PartyTempoTest::healer).findFirst().orElseThrow();
        var third = allies.stream().filter(a -> !healer(a)).findFirst().orElseThrow();
        assertEquals(medic, support(medic, Budget.FULL));
        var rows = new ArrayList<String>();
        for (int level = 1; level <= 3; level++) {
            for (var gear : Gear.values()) {
                for (int mp : List.of(0, -1)) {
                    var hero = DamageStressTest.hero(bundle, level, gear, mp);
                    assertFalse(healer(hero));
                    for (var party : Party.values()) {
                        for (var budget : Budget.values()) {
                            if (party == Party.SOLO && budget != Budget.OFF) {
                                continue;
                            }
                            var helper = support(medic, budget);
                            var entries = switch (party) {
                                case SOLO -> List.of(hero, enemy);
                                case DUO -> List.of(hero, helper, enemy);
                                case TRIO -> List.of(hero, helper, third, enemy);
                            };
                            var scenario = new Scenario("party", entries, new Inventory(Map.of()), Map.of(), 0);
                            for (var policy : List.of(Policy.BASIC_V1, Policy.TACTICAL_V1)) {
                                for (int seed = 0; seed < 20; seed++) {
                                    rows.add(level + "," + gear + "," + hero.mp() + "," + party + "," + budget
                                        + "," + policy + "," + seed + "," + measure(scenario, policy, seed, budget));
                                }
                            }
                        }
                    }
                }
            }
        }
        assertEquals(8640, rows.size());
        System.out.println("F21_PARTY rows=8640 medic=" + medic.definition().id() + " third=" + third.definition().id());
        System.out.println("level,gear,heroMP,party,budget,policy,seed,end,rounds,fallen,hp,spentMP,planned,casts,restored");
        rows.forEach(System.out::println);
    }
}
