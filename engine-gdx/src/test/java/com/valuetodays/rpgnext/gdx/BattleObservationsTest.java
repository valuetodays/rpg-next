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
