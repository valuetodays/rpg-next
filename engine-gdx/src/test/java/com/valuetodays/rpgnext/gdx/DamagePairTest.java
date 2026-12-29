package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Policy;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Report;
import com.valuetodays.rpgnext.gdx.DamageResearchTest.Model;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DamagePairTest {
    private static final int LIMIT = 128;
    private static final int SEEDS = 20;
    @TempDir Path root;

    private static final class Hits implements ToIntFunction<int[]> {
        final Model model;
        long count, floor, theoretical, loss;
        Hits(Model model) {
            this.model = model;
        }

        @Override public int applyAsInt(int[] v) {
            var hit = DamageResearchTest.evaluate(model,
                new DamageResearchTest.Input(v[0], v[1], v[2], v[3], v[4] != 0));
            count++;
            floor += hit.theoretical() == 1 ? 1 : 0;
            theoretical += hit.theoretical();
            loss += hit.loss();
            return hit.loss();
        }
    }

    private record Sample(BattleSimulation.Scenario scenario, Report baseline) {}

    private static String row(Report report, Hits hits) {
        var party = report.terminal().stream().filter(v -> v.definition().side() == Side.PARTY).toList();
        return String.join(",", report.scenarioId(), report.policy().name(), String.valueOf(report.seed()),
            hits.model.name(), report.end().name(), String.valueOf(report.rounds()),
            String.valueOf(party.stream().mapToLong(BattleEngine.View::hp).sum()),
            String.valueOf(party.stream().mapToLong(BattleEngine.View::mp).sum()),
            String.valueOf(report.fallenParty()),
            String.valueOf(report.consumed().values().stream().mapToLong(Integer::longValue).sum()),
            String.valueOf(hits.count), String.valueOf(hits.floor), String.valueOf(hits.theoretical),
            String.valueOf(hits.loss));
    }

    private static String measure(IsolatedDamageEngine isolated, Sample sample, Model model) throws Exception {
        var ref = sample.baseline();
        var hits = new Hits(model);
        var result = isolated.run(sample.scenario(), ref.policy(), ref.seed(), ref.maxRounds(), hits);
        assertEquals(ref.scenarioId(), result.scenarioId());
        assertEquals(ref.policy(), result.policy());
        assertEquals(ref.seed(), result.seed());
        assertEquals(ref.maxRounds(), result.maxRounds());
        assertEquals(ref.initial(), result.initial());
        assertEquals(ref.initialBag(), result.initialBag());
        if (model == Model.M0) {
            assertEquals(ref, result, () -> ref.scenarioId() + "/" + ref.policy() + "/" + ref.seed());
        }
        assertTrue(hits.count > 0);
        return row(result, hits);
    }

    @Test void everyM0TraceMatchesBeforePairedCandidates() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var routes = BattleObservations.captureEachRoute(bundle, root.resolve("routes"));
        assertEquals(8, routes.size());
        var sources = new TreeMap<String, BattleSimulation.Scenario>();
        for (var route : routes) {
            for (var source : route.observed().values()) {
                assertNull(sources.put(source.scenario().id(), source.scenario()));
            }
        }
        assertEquals(12, sources.size());
        var cases = new ArrayList<Sample>();
        for (var scenario : sources.values()) {
            for (var policy : List.of(Policy.BASIC_V1, Policy.TACTICAL_V1)) {
                for (long seed = 0; seed < SEEDS; seed++) {
                    cases.add(new Sample(scenario, BattleSimulation.run(scenario, policy, seed, LIMIT)));
                }
            }
        }
        var rows = new ArrayList<String>();
        try (var isolated = new IsolatedDamageEngine(root)) {
            assertNotSame(BattleEngine.class, isolated.loadClass(BattleEngine.class.getName()));
            assertThrows(NoSuchFieldException.class, () -> BattleEngine.class.getField("research"));
            for (var sample : cases) {
                rows.add(measure(isolated, sample, Model.M0));
            }
            for (var model : List.of(Model.M1_HALF_D, Model.M2_K7, Model.M2_K14, Model.M3, Model.M4_M150_SUB)) {
                for (var sample : cases) {
                    rows.add(measure(isolated, sample, model));
                }
            }
        }
        assertEquals(2880, rows.size());
        for (var sample : cases) {
            var ref = sample.baseline();
            assertEquals(ref, BattleSimulation.run(sample.scenario(), ref.policy(), ref.seed(), LIMIT));
        }
        System.out.println("F21_PAIRS traceEqual=" + cases.size() + " rows=" + rows.size());
        System.out.println("scenario,policy,seed,model,end,rounds,hp,mp,fallen,items,hits,floor,theoretical,loss");
        rows.forEach(System.out::println);
    }
}
