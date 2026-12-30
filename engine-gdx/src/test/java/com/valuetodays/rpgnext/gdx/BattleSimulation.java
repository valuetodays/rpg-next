package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattlePhase;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Kind;
import com.valuetodays.rpgnext.core.battle.BattleEngine.RoundResult;
import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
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
        SKILL_PROBE_V1(Kind.SKILL), WAIT_PROBE_V1(Kind.WAIT), TACTICAL_V1(Kind.ATTACK);

        private final Kind preferred;
        Policy(Kind preferred) {
            this.preferred = preferred;
        }

        int choose(BattleEngine battle, BattleCommandSelection selection, List<BattleCommandSelection.Option> options) {
            if (this == TACTICAL_V1) {
                var actor = battle.combatant(selection.actorId());
                if (actor.statuses().contains(BattleEngine.Status.SLEEP)
                    || actor.statuses().contains(BattleEngine.Status.CONFUSE)) {
                    for (int i = 0; i < options.size(); i++) {
                        if (options.get(i).command().kind() == Kind.WAIT) {
                            return i;
                        }
                    }
                }
                var covered = new HashSet<String>();
                for (var command : selection.chosen()) {
                    covered.addAll(usefulRecoveryTargets(battle, command));
                }
                int best = -1;
                int bestRank = Integer.MAX_VALUE;
                for (int i = 0; i < options.size(); i++) {
                    var command = options.get(i).command();
                    int rank = tacticalRank(battle, command, covered);
                    if (rank < bestRank) {
                        best = i;
                        bestRank = rank;
                    }
                }
                if (best >= 0) {
                    return best;
                }
            }
            return choose(options);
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

    private static SkillDefinition skill(BattleEngine battle, Command command) {
        return battle.combatant(command.actorId()).skills().stream()
            .filter(s -> s.id().equals(command.skillId())).findFirst().orElseThrow();
    }

    private static boolean lowHp(View target) {
        return target.hp() > 0 && (long) target.hp() * 2 <= target.definition().maxHp();
    }

    private static List<String> usefulRecoveryTargets(BattleEngine battle, Command command) {
        if (command.kind() == Kind.ITEM) {
            var target = battle.combatant(command.targetId());
            var medicine = battle.medicines().get(command.itemId());
            if (target.hp() > 0 && (medicine.hp() > 0 && lowHp(target)
                || medicine.curePoison() && target.statuses().contains(BattleEngine.Status.POISON))) {
                return List.of(command.targetId());
            }
        } else if (command.kind() == Kind.SKILL) {
            var skill = skill(battle, command);
            if (skill.effect() == Effect.REVIVE || skill.effect() == Effect.HEAL || skill.effect() == Effect.CLEANSE) {
                var targets = skill.target().group() ? battle.skillTargets(command.actorId(), command.skillId())
                    : List.of(command.targetId());
                return targets.stream().filter(id -> {
                    var target = battle.combatant(id);
                    return switch (skill.effect()) {
                        case REVIVE -> target.hp() == 0;
                        case HEAL -> skill.power() > 0 && lowHp(target);
                        case CLEANSE -> target.hp() > 0 && !target.statuses().isEmpty();
                        default -> false;
                    };
                }).toList();
            }
        }
        return List.of();
    }

    private static int tacticalRank(BattleEngine battle, Command command, java.util.Set<String> covered) {
        boolean useful = usefulRecoveryTargets(battle, command).stream().anyMatch(id -> !covered.contains(id));
        if (command.kind() == Kind.SKILL) {
            return switch (skill(battle, command).effect()) {
                case REVIVE -> useful ? 0 : Integer.MAX_VALUE;
                case HEAL -> useful ? 1 : Integer.MAX_VALUE;
                case CLEANSE -> useful ? 2 : Integer.MAX_VALUE;
                case DAMAGE -> 4;
                default -> Integer.MAX_VALUE;
            };
        }
        return command.kind() == Kind.ITEM && useful ? 3 : Integer.MAX_VALUE;
    }

    enum End { VICTORY, DEFEAT, ESCAPED, TIMEOUT }

    record Scenario(String id, List<Entry> entries, Inventory bag, Map<String, Medicine> medicines,
                    int escapeChance, List<BattlePhase> phases) {
        Scenario(String id, List<Entry> entries, Inventory bag, Map<String, Medicine> medicines, int escapeChance) {
            this(id, entries, bag, medicines, escapeChance, List.of());
        }

        Scenario {
            phases = List.copyOf(phases);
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
            return new BattleEngine(entries, new Random(seed)::nextInt, bag, medicines, escapeChance, phases);
        }
    }

    record Turn(List<Command> commands, RoundResult result, String enteredPhase,
                BattleEngine.PhaseCause cause) {
        Turn(List<Command> commands, RoundResult result) {
            this(commands, result, null, null);
        }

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

    static List<Command> commands(BattleEngine battle, Policy policy) {
        var select = new BattleCommandSelection(battle);
        while (!select.ready()) {
            var options = select.options();
            if (options.isEmpty()) {
                throw new IllegalStateException("No legal commands for " + select.actorId());
            }
            select.move(policy.choose(battle, select, options) - select.cursor());
            select.choose();
        }
        // An all-AI round legitimately has an empty player batch.
        return select.commands();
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
            var commands = commands(battle, policy);
            int before = battle.round();
            var result = battle.resolve(commands);
            if (battle.round() != before + 1 || result.round() != battle.round()
                || result.result() != battle.result()) {
                throw new IllegalStateException("Inconsistent battle round result");
            }
            // Confirmation is not another round. Preserve pre-transition action snapshots.
            var transition = battle.pendingTransition();
            var cause = battle.pendingCause();
            if (transition != null) {
                battle.confirmTransition(transition);
            }
            turns.add(new Turn(commands, result, transition == null ? null : transition.phaseId(), cause));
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
