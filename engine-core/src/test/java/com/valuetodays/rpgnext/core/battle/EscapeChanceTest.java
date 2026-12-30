package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EscapeChanceTest {
    private static final List<BattleEngine.Entry> ENTRIES = List.of(
        BattleEngine.Entry.full(new CombatantDefinition("hero", "Hero", Side.PARTY, true, 20, 0, 4, 1, 9), List.of()),
        BattleEngine.Entry.full(new CombatantDefinition("foe", "Foe", Side.ENEMY, false, 20, 0, 4, 1, 1), List.of()));
    private static final List<BattleEngine.Command> ESCAPE = List.of(BattleEngine.Command.escape("hero"));

    private boolean attempt(int chance, int roll) {
        var draws = new java.util.ArrayList<Integer>();
        var battle = new BattleEngine(ENTRIES, bound -> {
            if (bound == 100) {
                draws.add(roll);
                return roll;
            }
            assertEquals(1, bound);
            return 0;
        }, Inventory.empty(), Map.of(), chance);
        if (chance == 0) {
            assertFalse(battle.escapeAllowed());
            assertThrows(IllegalArgumentException.class, () -> battle.resolve(ESCAPE));
            assertEquals(0, battle.round());
            assertTrue(draws.isEmpty());
            return false;
        }
        var round = battle.resolve(ESCAPE);
        assertEquals(chance == 100 ? List.of() : List.of(roll), draws);
        boolean success = round.result() == BattleEngine.Result.ESCAPED;
        assertEquals(success ? BattleEngine.Outcome.ESCAPE_SUCCEEDED : BattleEngine.Outcome.ESCAPE_FAILED,
            round.actions().getFirst().outcome());
        assertEquals(success ? 20 : 17, battle.combatant("hero").hp());
        if (!success) {
            assertEquals(BattleEngine.Result.ONGOING, round.result());
            assertEquals(BattleEngine.Outcome.ATTACK, round.actions().getLast().outcome());
        }
        return success;
    }

    @Test
    void everyIntegerChanceHasExactlyTheExpectedWinningRolls() {
        int total = 0;
        for (int chance = 0; chance <= 100; chance++) {
            int wins = 0;
            for (int roll = 0; roll < 100; roll++) {
                boolean escaped = attempt(chance, roll);
                assertEquals(roll < chance, escaped, "chance=" + chance + " roll=" + roll);
                if (escaped) {
                    wins++;
                }
            }
            assertEquals(chance, wins);
            total += wins;
        }
        System.out.println("F23_ESCAPE grid=10100 disabled=100 escaped=" + total);
    }

    @Test
    void seededDistributionMatchesTheCumulativeRollHistogram() {
        var random = new Random(2311L);
        int[] histogram = new int[100];
        int wins = 0;
        for (int i = 0; i < 10000; i++) {
            int roll = random.nextInt(100);
            histogram[roll]++;
            if (attempt(37, roll)) {
                wins++;
            }
        }
        assertEquals(java.util.Arrays.stream(histogram, 0, 37).sum(), wins);
        System.out.println("F23_ESCAPE seed=2311 chance=37 trials=10000 escaped=" + wins);
    }

    @Test
    void outOfRangeValuesAreRejectedWithoutClamping() {
        for (int invalid : List.of(-1, 101)) {
            assertThrows(IllegalArgumentException.class, () ->
                new BattleEngine(ENTRIES, bound -> 0, Inventory.empty(), Map.of(), invalid));
        }
        for (int roll : List.of(-1, 100)) {
            assertThrows(IllegalStateException.class, () -> attempt(37, roll));
        }
    }
}
