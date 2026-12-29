package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.AiTarget;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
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

/** Equal total HP, not equal damage potential. Only enemy targeting varies within each speed cell. */
class EnemyTempoTest {
    private static final List<String> IDS = List.of("probe_a", "probe_b", "probe_c");

    private static Scenario scenario(List<Entry> party, int count, int attack, int speed, AiTarget target) {
        var entries = new ArrayList<>(party);
        for (var id : IDS.subList(0, count)) {
            var enemy = new CombatantDefinition(id, id, Side.ENEMY, false, 120 / count, 0, attack, 4, speed);
            entries.add(Entry.full(enemy, List.of(), target));
        }
        assertEquals(120, entries.stream().filter(e -> e.definition().side() == Side.ENEMY)
            .mapToInt(Entry::hp).sum());
        return new Scenario("enemy_tempo", entries, new Inventory(Map.of()), Map.of(), 0);
    }

    private static String run(Scenario scenario, Policy policy, int seed, int speed, AiTarget target) {
        var report = BattleSimulation.run(scenario, policy, seed, 128);
        assertEquals(report, BattleSimulation.run(scenario, policy, seed, 128));
        var first = report.turns().getFirst().result().actions().getFirst();
        assertEquals(speed == 13, IDS.contains(first.actorId()));
        int attacks = 0, damage = 0, dead = 0, wasted = 0, partyActions = 0;
        for (var turn : report.turns()) {
            String focused = null;
            for (var action : turn.result().actions()) {
                if (!IDS.contains(action.actorId())) {
                    if (action.outcome() == Outcome.ATTACK || action.outcome() == Outcome.SKILL) {
                        partyActions++;
                    }
                    continue;
                }
                if (action.outcome() == Outcome.ATTACK) {
                    attacks++;
                    damage += action.amount();
                } else if (action.outcome() == Outcome.SKIPPED && "dead".equals(action.detail())) {
                    dead++;
                    continue;
                } else {
                    assertEquals(Outcome.SKIPPED, action.outcome());
                    assertEquals("target dead", action.detail());
                    wasted++;
                }
                assertNotNull(action.targetId());
                if (target != AiTarget.RANDOM && focused != null) {
                    assertEquals(focused, action.targetId());
                }
                focused = action.targetId();
            }
        }
        assertTrue(attacks + dead + wasted <= report.rounds() * (scenario.entries().size() - 3));
        return report.end() + "," + report.rounds() + "," + report.fallenParty() + "," + partyActions + ","
            + attacks + "," + damage + "," + dead + "," + wasted;
    }

    @Test void compareEnemyCountTargetSelectionAndInitiative() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var allies = bundle.base().battle().companions().stream()
            .map(c -> CharacterState.start(c.growth(), c.startingLevel()).restoredAtCamp().battleEntry()).toList();
        assertEquals(2, allies.size());
        var rows = new ArrayList<String>();
        for (int level : List.of(1, 3)) {
            for (var gear : List.of(Gear.NONE, Gear.BOTH)) {
                var party = new ArrayList<Entry>();
                party.add(DamageStressTest.hero(bundle, level, gear, -1));
                party.addAll(allies);
                for (int count = 1; count <= 3; count++) {
                    for (int attack : List.of(12, 16)) {
                        for (int speed : List.of(8, 12, 13)) {
                            for (var target : List.of(AiTarget.RANDOM, AiTarget.FIRST, AiTarget.LOWEST_HP)) {
                                var scenario = scenario(party, count, attack, speed, target);
                                for (var policy : List.of(Policy.BASIC_V1, Policy.TACTICAL_V1)) {
                                    for (int seed = 0; seed < 20; seed++) {
                                        rows.add(level + "," + gear + "," + count + "," + attack + "," + speed
                                            + "," + target + "," + policy + "," + seed + ","
                                            + run(scenario, policy, seed, speed, target));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        assertEquals(8640, rows.size());
        System.out.println("F21_ENEMY rows=8640 totalHP=120");
        System.out.println("level,gear,count,attack,speed,target,policy,seed,end,rounds,fallen,"
            + "partyActions,attacks,damage,dead,wasted");
        rows.forEach(System.out::println);
    }
}
