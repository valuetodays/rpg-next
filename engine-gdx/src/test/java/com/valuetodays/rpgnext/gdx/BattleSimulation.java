package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Kind;
import com.valuetodays.rpgnext.core.battle.BattleEngine.RoundResult;
import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.TreeMap;

/** Development-only, bounded single-encounter runner using the real battle and command selection. */
final class BattleSimulation {
    static final int MAX_ROUNDS = 1000;
    private BattleSimulation() {}

    // Probes exercise legal choices; they are not claims about optimal or typical player behavior.
    enum Policy {
        BASIC_V1(Kind.ATTACK), ESCAPE_PROBE_V1(Kind.ESCAPE), ITEM_PROBE_V1(Kind.ITEM),
        SKILL_PROBE_V1(Kind.SKILL), WAIT_PROBE_V1(Kind.WAIT);

        private final Kind preferred;
        Policy(Kind preferred) {
            this.preferred = preferred;
        }

        int choose(List<BattleCommandSelection.Option> options) {
            for (Kind kind : List.of(preferred, Kind.ATTACK, Kind.DEFEND, Kind.WAIT)) {
                for (int i = 0; i < options.size(); i++) {
                    if (options.get(i).command().kind() == kind) {
                        return i;
                    }
                }
            }
            throw new IllegalStateException("No supported legal command");
        }
    }

    enum End { VICTORY, DEFEAT, ESCAPED, TIMEOUT }

    record Scenario(String id, List<Entry> entries, Inventory bag, Map<String, Medicine> medicines,
                    int escapeChance) {
        Scenario {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Scenario ID required");
            }
            entries = List.copyOf(entries);
            Objects.requireNonNull(bag);
            medicines = Map.copyOf(medicines);
            if (escapeChance < 0 || escapeChance > 100) {
                throw new IllegalArgumentException("Invalid escape chance");
            }
        }

        BattleEngine newBattle(long seed) {
            return new BattleEngine(entries, new Random(seed)::nextInt, bag, medicines, escapeChance);
        }
    }

    record Turn(List<Command> commands, RoundResult result) {
        Turn {
            commands = List.copyOf(commands);
            Objects.requireNonNull(result);
        }
    }

    record Report(String scenarioId, Policy policy, long seed, int maxRounds, End end,
                  BattleEngine.Result engineResult, List<View> initial, List<View> terminal,
                  Inventory initialBag, Inventory terminalBag, Map<String, Integer> consumed,
                  List<Turn> turns) {
        Report {
            initial = List.copyOf(initial);
            terminal = List.copyOf(terminal);
            consumed = Map.copyOf(consumed);
            turns = List.copyOf(turns);
        }

        int rounds() {
            return turns.size();
        }

        long fallenParty() {
            return terminal.stream().filter(v -> v.definition().side() == Side.PARTY && v.hp() == 0).count();
        }
    }

    static Report run(Scenario scenario, Policy policy, long seed, int maxRounds) {
        Objects.requireNonNull(scenario);
        Objects.requireNonNull(policy);
        if (maxRounds < 1 || maxRounds > MAX_ROUNDS) {
            throw new IllegalArgumentException("maxRounds must be 1.." + MAX_ROUNDS);
        }
        var battle = scenario.newBattle(seed);
        var initial = battle.combatants();
        var initialBag = battle.bag();
        var turns = new ArrayList<Turn>();
        while (battle.result() == BattleEngine.Result.ONGOING && turns.size() < maxRounds) {
            var select = new BattleCommandSelection(battle);
            while (!select.ready()) {
                var options = select.options();
                if (options.isEmpty()) {
                    throw new IllegalStateException("No legal commands for " + select.actorId());
                }
                select.move(policy.choose(options) - select.cursor());
                select.choose();
            }
            // An all-AI round legitimately has an empty player batch.
            var commands = select.commands();
            int before = battle.round();
            var result = battle.resolve(commands);
            if (battle.round() != before + 1 || result.round() != battle.round()
                || result.result() != battle.result()) {
                throw new IllegalStateException("Inconsistent battle round result");
            }
            turns.add(new Turn(commands, result));
        }
        var end = switch (battle.result()) {
            case VICTORY -> End.VICTORY;
            case DEFEAT -> End.DEFEAT;
            case ESCAPED -> End.ESCAPED;
            case ONGOING -> End.TIMEOUT;
        };
        var consumed = new TreeMap<String, Integer>();
        for (var entry : initialBag.counts().entrySet()) {
            int used = entry.getValue() - battle.bag().count(entry.getKey());
            if (used > 0) {
                consumed.put(entry.getKey(), used);
            }
        }
        return new Report(scenario.id(), policy, seed, maxRounds, end, battle.result(), initial,
            battle.combatants(), initialBag, battle.bag(), consumed, turns);
    }
}
