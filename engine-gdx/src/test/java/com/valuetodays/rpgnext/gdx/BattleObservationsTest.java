package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.valuetodays.rpgnext.gdx.BattleSimulation.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleObservationsTest {
    @TempDir Path work;

    @Test void formalEncounterCatalogUsesOnlyObservedRoundZeroAndOneHundredIndependentSeeds() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalog = BattleObservations.capture(bundle, work.resolve("routes"));
        assertEquals(bundle.manifest().revision(), catalog.revision());
        assertEquals(bundle.base().battle().encounters().keySet(), catalog.triggers().keySet());
        assertFalse(catalog.observed().isEmpty());
        assertTrue(catalog.triggers().entrySet().stream().filter(e -> !e.getValue().isEmpty())
            .allMatch(e -> catalog.observed().containsKey(e.getKey())), "Formal authored encounters must be observed");
        int total = 0;
        for (String id : catalog.triggers().keySet()) {
            if (!catalog.observed().containsKey(id)) {
                System.out.println("F15_UNOBSERVED " + id + " " + catalog.status(id)
                    + " triggers=" + catalog.triggers().get(id));
                continue;
            }
            var source = catalog.observed().get(id);
            assertTrue(catalog.triggers().get(id).contains(source.map() + "/" + source.event()));
            assertTrue(catalog.routes().contains(source.route()));
            var first = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 100, 128);
            var repeated = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 100, 128);
            assertEquals(first, repeated);
            assertEquals(100, first.counts().values().stream().mapToInt(Integer::intValue).sum());
            assertEquals(100, first.samples().stream().map(BattleObservations.Sample::seed).distinct().count());
            assertEquals(1.0, java.util.Arrays.stream(End.values()).mapToDouble(first::ratio).sum(), 1e-10);
            assertTrue(first.min() <= first.median() && first.median() <= first.p95() && first.p95() <= first.max());
            assertEquals(0, first.samples().getFirst().seed());
            assertEquals(99, first.samples().getLast().seed());
            // A sample is independent of the route that supplied the initial state.
            assertEquals(source.scenario().newBattle(0).combatants(), source.scenario().newBattle(99).combatants());
            System.out.println(BattleObservations.summary(catalog, id, first));
            total += first.samples().size();
        }
        System.out.println("F15_CATALOG revision=" + catalog.revision() + " loaded=" + catalog.triggers().size()
            + " observed=" + catalog.observed().size() + " routes=" + catalog.routes() + " samples=" + total);
    }

    @Test void eachCompletedRouteKeepsItsOwnRealStartingStateAndPairedSeeds() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalogs = BattleObservations.captureEachRoute(bundle, work.resolve("all-routes"));
        assertEquals(List.copyOf(StoryCoverage.ROUTES.keySet()),
            catalogs.stream().flatMap(catalog -> catalog.routes().stream()).toList());
        var baselineSources = new java.util.TreeMap<String, BattleObservations.Source>();
        var baselineBatches = new java.util.TreeMap<String, BattleObservations.Batch>();
        int sources = 0;
        int comparisons = 0;
        int samples = 0;
        for (var catalog : catalogs) {
            String route = catalog.routes().getFirst();
            assertEquals(bundle.manifest().revision(), catalog.revision());
            for (String id : catalog.triggers().keySet()) {
                if (!catalog.observed().containsKey(id)) {
                    System.out.println("F15_ROUTE_ABSENT route=" + route + " encounter=" + id
                        + " status=" + catalog.status(id));
                    continue;
                }
                var source = catalog.observed().get(id);
                assertEquals(route, source.route());
                assertTrue(catalog.triggers().get(id).contains(source.map() + "/" + source.event()));
                var battle = source.scenario().newBattle(0);
                var party = battle.combatants().stream()
                    .filter(v -> v.definition().side() == CombatantDefinition.Side.PARTY)
                    .map(v -> v.definition().id() + ":hp=" + v.hp() + "/" + v.definition().maxHp()
                        + ":mp=" + v.mp() + "/" + v.definition().maxMp() + ":atk=" + v.definition().attack()
                        + ":def=" + v.definition().defense() + ":spd=" + v.definition().speed())
                    .toList();
                System.out.println("F15_ROUTE_STATE scenario=" + source.scenario().id() + " party=" + party
                    + " bag=" + new java.util.TreeMap<>(battle.bag().counts()));
                var batch = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 20, 128);
                assertEquals(20, batch.counts().values().stream().mapToInt(Integer::intValue).sum());
                System.out.println(BattleObservations.summary(catalog, id, batch));
                sources++;
                samples += batch.samples().size();
                if (!baselineSources.containsKey(id)) {
                    baselineSources.put(id, source);
                    baselineBatches.put(id, batch);
                    continue;
                }
                var first = baselineSources.get(id);
                var firstBatch = baselineBatches.get(id);
                var paired = BattleObservations.pair(first, firstBatch, source, batch);
                assertEquals(20, paired.size());
                assertEquals(firstBatch.samples(), paired.stream().map(BattleObservations.Pair::baseline).toList());
                assertEquals(batch.samples(), paired.stream().map(BattleObservations.Pair::comparison).toList());
                long changed = paired.stream().filter(p -> p.baseline().end() != p.comparison().end()).count();
                double roundDelta = paired.stream().mapToInt(p -> p.comparison().rounds() - p.baseline().rounds()).average().orElseThrow();
                double hpLossDelta = paired.stream().mapToLong(p ->
                    (p.comparison().hpBefore() - p.comparison().hpAfter())
                        - (p.baseline().hpBefore() - p.baseline().hpAfter())).average().orElseThrow();
                System.out.println("F15_ROUTE_PAIR encounter=" + id + " baseline=" + first.scenario().id()
                    + " comparison=" + source.scenario().id() + " n=" + paired.size()
                    + " changedEnd=" + changed + " meanRoundDelta=" + roundDelta + " meanHpLossDelta=" + hpLossDelta);
                comparisons++;
            }
        }
        assertTrue(comparisons > 0, "Expected shared encounters across completed formal routes");
        assertEquals(sources - baselineSources.size(), comparisons);
        assertEquals(sources * 20, samples);
        System.out.println("F15_ROUTE_MATRIX routes=" + catalogs.size() + " sources=" + sources
            + " pairs=" + comparisons + " samples=" + samples);
    }

    @Test void pairedComparisonRejectsDifferentSeedsAndRoundLimits() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalog = BattleObservations.capture(bundle, work.resolve("pair-validation"));
        var source = catalog.observed().values().iterator().next();
        var first = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 2, 128);
        var second = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 1, 2, 128);
        var shortBatch = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 2, 1);
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.pair(source, first, source, second));
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.pair(source, first, source, shortBatch));
        var identical = BattleObservations.pair(source, first, source, first);
        assertEquals(2, identical.size());
        assertTrue(identical.stream().allMatch(pair -> pair.baseline().equals(pair.comparison())));
    }

    @Test void tacticalAndBasicUseIdenticalRealRouteStatesAndPairedSeeds() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalogs = BattleObservations.captureEachRoute(bundle, work.resolve("policy-routes"));
        int sourceCount = 0;
        int pairCount = 0;
        for (var catalog : catalogs) {
            for (var source : catalog.observed().values()) {
                var basic = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 20, 128);
                var tactical = BattleObservations.simulate(source.scenario(), Policy.TACTICAL_V1, 0, 20, 128);
                assertEquals(tactical, BattleObservations.simulate(source.scenario(), Policy.TACTICAL_V1, 0, 20, 128));
                assertEquals(20, basic.counts().values().stream().mapToInt(Integer::intValue).sum());
                assertEquals(20, tactical.counts().values().stream().mapToInt(Integer::intValue).sum());
                var pairs = BattleObservations.pair(source, basic, source, tactical);
                assertEquals(20, pairs.size());
                assertTrue(pairs.stream().allMatch(p -> p.baseline().hpBefore() == p.comparison().hpBefore()
                    && p.baseline().mpBefore() == p.comparison().mpBefore()));
                System.out.println("F15_POLICY_BASE " + BattleObservations.summary(catalog, source.encounter(), basic));
                System.out.println("F15_POLICY_CMP " + BattleObservations.summary(catalog, source.encounter(), tactical));
                long endChanges = pairs.stream().filter(p -> p.baseline().end() != p.comparison().end()).count();
                double rounds = pairs.stream().mapToInt(p -> p.comparison().rounds() - p.baseline().rounds()).average().orElseThrow();
                double hp = pairs.stream().mapToLong(p -> p.comparison().hpAfter() - p.baseline().hpAfter()).average().orElseThrow();
                double mp = pairs.stream().mapToLong(p -> p.comparison().mpAfter() - p.baseline().mpAfter()).average().orElseThrow();
                long medicineDelta = pairs.stream().mapToLong(p ->
                    p.comparison().consumed().values().stream().mapToInt(Integer::intValue).sum()
                        - p.baseline().consumed().values().stream().mapToInt(Integer::intValue).sum()).sum();
                System.out.println("F15_POLICY_PAIR scenario=" + source.scenario().id() + " n=" + pairs.size()
                    + " changedEnd=" + endChanges + " meanRoundDelta=" + rounds + " meanHpEndDelta=" + hp
                    + " meanMpEndDelta=" + mp + " medicineUnitsDelta=" + medicineDelta);
                sourceCount++;
                pairCount += pairs.size();
            }
        }
        assertTrue(sourceCount > 0);
        assertEquals(sourceCount * 20, pairCount);
        System.out.println("F15_POLICY_MATRIX routes=" + catalogs.size() + " sources=" + sourceCount
            + " pairs=" + pairCount + " samples=" + pairCount * 2);
    }

    @Test void batchCountsTimeoutInDenominatorAndValidatesBounds() {
        var a = new BattleEngine.Entry(new CombatantDefinition("a", "A", CombatantDefinition.Side.PARTY,
            true, 40, 10, 1, 0, 20), 40, 3, java.util.Set.of(), List.of());
        var z = new BattleEngine.Entry(new CombatantDefinition("z", "Z", CombatantDefinition.Side.ENEMY,
            false, 40, 10, 1, 0, 1), 40, 0, java.util.Set.of(), List.of());
        var scenario = new Scenario("two-seeds", List.of(a, z), Inventory.empty(), Map.of(), 50);
        var report = BattleObservations.simulate(scenario, Policy.ESCAPE_PROBE_V1, 0, 3, 1);
        assertEquals(3, report.samples().size());
        assertEquals(End.TIMEOUT, report.samples().getFirst().end());
        assertEquals(End.ESCAPED, report.samples().getLast().end());
        assertEquals(1.0, report.ratio(End.TIMEOUT) + report.ratio(End.ESCAPED), 1e-10);
        assertEquals(1, report.min());
        assertEquals(1.0, report.median());
        assertEquals(1, report.p95());
        assertEquals(1, report.max());
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.simulate(scenario, Policy.BASIC_V1, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.simulate(scenario, Policy.BASIC_V1, 0, 1001, 1));
        assertThrows(ArithmeticException.class, () -> BattleObservations.simulate(scenario, Policy.BASIC_V1, Long.MAX_VALUE, 2, 1));
    }
}
