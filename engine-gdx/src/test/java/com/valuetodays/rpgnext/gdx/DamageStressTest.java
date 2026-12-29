package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Policy;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Scenario;
import com.valuetodays.rpgnext.gdx.DamageResearchTest.Model;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Synthetic one-on-one stress grid, kept separate from captured route observations. */
class DamageStressTest {
    @TempDir Path root;
    private static final int LIMIT = 32;
    private enum Gear { NONE, SWORD, COAT, BOTH }

    private static Entry hero(StoryContentBundle bundle, int level, Gear gear, int mp) {
        var pack = bundle.base();
        var actor = CharacterState.start(pack.battle().heroGrowth(), level);
        if (gear == Gear.SWORD || gear == Gear.BOTH) {
            actor = actor.equip((Equipment) pack.inventory().item("sword"));
        }
        if (gear == Gear.COAT || gear == Gear.BOTH) {
            actor = actor.equip((Equipment) pack.inventory().item("coat"));
        }
        var entry = actor.restoredAtCamp().battleEntry();
        return new Entry(entry.definition(), entry.hp(), mp < 0 ? entry.mp() : mp, entry.statuses(),
            entry.skills(), entry.baseAttributes(), entry.fixedAttributes(), entry.equipmentPercent(), entry.aiTarget());
    }

    private static Scenario duel(Entry player, int attack, int defense, String name) {
        var enemy = Entry.full(new CombatantDefinition("probe", "Probe", Side.ENEMY, false,
            60, 0, attack, defense, 9), List.of());
        return new Scenario(name, List.of(player, enemy), new Inventory(Map.of()), Map.of(), 0);
    }

    @Test void realGrowthAndEquipmentRespectTheFirstSkillCostBoundary() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var base = hero(bundle, 1, Gear.NONE, -1);
        var geared = hero(bundle, 1, Gear.BOTH, -1);
        assertEquals(10, base.definition().attack());
        assertEquals(3, base.definition().defense());
        assertEquals(13, geared.definition().attack());
        assertEquals(5, geared.definition().defense());
        assertEquals(14, hero(bundle, 3, Gear.NONE, -1).definition().attack());
        for (int mp : List.of(0, 2, 3)) {
            var s = duel(hero(bundle, 1, Gear.NONE, mp), 12, 10, "threshold");
            var report = BattleSimulation.run(s, Policy.TACTICAL_V1, 0, LIMIT);
            var first = report.turns().getFirst().commands().getFirst();
            assertEquals(mp == 3 ? "SKILL" : "ATTACK", first.kind().name());
        }
    }

    static List<DamagePairTest.Sample> scenarios(List<String> prefixes) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var cases = new ArrayList<DamagePairTest.Sample>();
        for (int level = 1; level <= 3; level++) {
            for (var gear : Gear.values()) {
                for (int mp : List.of(0, 2, 3, -1)) {
                    var player = hero(bundle, level, gear, mp);
                    for (int attack : List.of(6, 12)) {
                        for (int defense : List.of(3, 10, 14, 20, 30)) {
                            String id = "duel_" + prefixes.size();
                            var scenario = duel(player, attack, defense, id);
                            prefixes.add(level + "," + gear + "," + player.mp() + "," + attack + "," + defense + ",");
                            for (var policy : List.of(Policy.BASIC_V1, Policy.TACTICAL_V1)) {
                                var baseline = BattleSimulation.run(scenario, policy, 0, LIMIT);
                                cases.add(new DamagePairTest.Sample(scenario, baseline, prefixes.size() - 1));
                            }
                        }
                    }
                }
            }
        }
        assertEquals(480, prefixes.size());
        assertEquals(960, cases.size());
        return List.copyOf(cases);
    }

    @Test void fullFactorialDuelsRequireM0EqualityBeforeChangingFormula() throws Exception {
        var prefixes = new ArrayList<String>();
        var cases = scenarios(prefixes);
        var rows = new ArrayList<String>();
        try (var isolated = new IsolatedDamageEngine(root)) {
            assertEquals(Model.M0, Model.values()[0]);
            for (var model : Model.values()) {
                for (var sample : cases) {
                    rows.add(prefixes.get(sample.inputId()) + DamagePairTest.measure(isolated, sample, model));
                }
            }
        }
        assertEquals(5760, rows.size());
        for (var sample : cases) {
            var ref = sample.baseline();
            assertEquals(ref, BattleSimulation.run(sample.scenario(), ref.policy(), 0, LIMIT));
        }
        System.out.println("F21_STRESS synthetic traceEqual=960 rows=5760");
        System.out.println("level,gear,startMP,enemyAttack,enemyDefense,scenario,policy,seed,model,end,rounds,"
            + "hp,mp,fallen,items,hits,floor,theoretical,loss,inputId,skillMP,skillLoss");
        rows.forEach(System.out::println);
    }
}
