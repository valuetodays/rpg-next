package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.gdx.DamageResearchTest.Model;
import java.nio.file.Path;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Keep the 32-round measurements intact. Only extend their censored M0 traces. */
class DamageHorizonTest {
    @Test void replayEveryUnresolvedDuelWithIdenticalPrefix(@TempDir Path root) throws Exception {
        var samples = DamageStressTest.scenarios(new ArrayList<>());
        var rows = new ArrayList<String>();
        try (var isolated = new IsolatedDamageEngine(root)) {
            for (var sample : samples) {
                var before = sample.baseline();
                if (before.end() != BattleSimulation.End.TIMEOUT) {
                    continue;
                }
                assertEquals(32, before.rounds());
                var after = BattleSimulation.run(sample.scenario(), before.policy(), before.seed(), 128);
                assertTrue(after.rounds() > before.rounds());
                assertEquals(before.initial(), after.initial());
                assertEquals(before.initialBag(), after.initialBag());
                assertEquals(before.turns(), after.turns().subList(0, before.rounds()));
                var extended = new DamagePairTest.Sample(sample.scenario(), after, sample.inputId());
                rows.add(DamagePairTest.measure(isolated, extended, Model.M0));
            }
        }
        assertEquals(189, rows.size());
        System.out.println("F21_HORIZON prefixEqual=189 limit=128");
        System.out.println("scenario,policy,seed,model,end,rounds,hp,mp,fallen,items,hits,floor,theoretical,loss,"
            + "inputId,skillMP,skillLoss");
        rows.forEach(System.out::println);
    }
}
