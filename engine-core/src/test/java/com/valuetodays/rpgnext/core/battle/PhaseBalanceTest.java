package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Result;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Synthetic M0 only. Equal nominal damage requirement, different action boundaries. */
class PhaseBalanceTest {
    private enum Mode { SINGLE, WAVES, FORM, ADD }
    private record Sample(Result result, int boundary, int rounds, int fallen, int pills, int hp) {}

    private static Entry actor(String id, boolean player, int hp) {
        return Entry.full(new CombatantDefinition(id, id, player ? Side.PARTY : Side.ENEMY, player,
            hp, 0, player ? 10 : 8, 0, player ? 10 : 5), List.of());
    }

    private static Sample play(Mode mode, int seed) {
        var random = new Random(seed);
        int first = switch (mode) {
            case WAVES -> 40;
            case ADD -> 60;
            default -> 80;
        };
        var phases = new ArrayList<BattlePhase>();
        if (mode != Mode.SINGLE) {
            var trigger = switch (mode) {
                case WAVES -> BattlePhase.Trigger.CLEAR;
                case FORM -> BattlePhase.Trigger.REPLACE;
                case ADD -> BattlePhase.Trigger.ADD;
                default -> throw new AssertionError(mode);
            };
            phases.add(new BattlePhase("second", trigger, mode == Mode.WAVES ? null : "boss",
                mode == Mode.WAVES ? 0 : 50, List.of(actor("extra", false, mode == Mode.ADD ? 20 : 40)),
                0, 0, BattlePhase.Cleanse.KEEP));
        }
        var medicine = new Medicine("pill", "Pill", 12, 0, false, Attributes.ZERO);
        var battle = new BattleEngine(List.of(actor("a", true, 18), actor("b", true, 18), actor("boss", false, first)),
            random::nextInt, new Inventory(Map.of("pill", 1)), Map.of("pill", medicine), 0, phases);
        int boundary = 0;
        while (battle.result() == Result.ONGOING && battle.round() < 32) {
            var target = battle.combatants().stream()
                .filter(v -> v.definition().side() == Side.ENEMY && v.hp() > 0).findFirst().orElseThrow();
            var commands = new ArrayList<Command>();
            boolean available = battle.bag().count("pill") != 0;
            for (String id : battle.awaitingCommands()) {
                if (available && battle.combatant(id).hp() <= 8) {
                    commands.add(Command.item(id, id, "pill"));
                    available = false;
                } else {
                    commands.add(Command.attack(id, target.definition().id()));
                }
            }
            battle.resolve(commands);
            if (battle.pendingTransition() != null) {
                assertEquals(0, boundary);
                boundary = battle.round();
                battle.confirmTransition(battle.pendingTransition());
            }
        }
        assertTrue(battle.result() == Result.VICTORY || battle.result() == Result.DEFEAT);
        var a = battle.combatant("a");
        var b = battle.combatant("b");
        return new Sample(battle.result(), boundary, battle.round(), (a.hp() == 0 ? 1 : 0) + (b.hp() == 0 ? 1 : 0),
            1 - battle.bag().count("pill"), a.hp() + b.hp());
    }

    @Test
    void compareFixedSeedsAtEqualNominalDamage() {
        for (var mode : Mode.values()) {
            var rows = new ArrayList<Sample>();
            for (int seed = 0; seed < 128; seed++) {
                var row = play(mode, seed);
                assertEquals(row, play(mode, seed));
                assertEquals(mode == Mode.SINGLE ? 0 : 2, row.boundary());
                rows.add(row);
            }
            System.out.printf("F23 mode=%s runs=128 wins=%d rounds=%d fallen=%d pills=%d remainingHp=%d%n",
                mode, rows.stream().filter(r -> r.result() == Result.VICTORY).count(),
                rows.stream().mapToInt(Sample::rounds).sum(), rows.stream().mapToInt(Sample::fallen).sum(),
                rows.stream().mapToInt(Sample::pills).sum(), rows.stream().mapToInt(Sample::hp).sum());
        }
    }
}
