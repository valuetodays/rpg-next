package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattlePhase;
import com.valuetodays.rpgnext.core.content.BattleContent;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventDefinition.GrantLoot;
import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyCondition;
import com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle;
import com.valuetodays.rpgnext.gdx.StoryAudit.Finding;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Local feasibility and review hints, kept separate from the historical story warning count. */
final class StoryBattleRisk {
    private StoryBattleRisk() {}

    static List<Finding> check(StoryContentBundle bundle, StoryIndex index) {
        var main = new HashSet<String>();
        for (var task : bundle.chapter().journal().tasks()) {
            if (task.main()) {
                main.add(task.startFlag());
                task.steps().forEach(step -> main.add(step.doneFlag()));
            }
        }
        main.add(bundle.base().ending().flag());
        var result = new ArrayList<Finding>();
        var used = new HashSet<String>();
        for (var node : index.nodes().values()) {
            money(node, main, result);
            for (var step : node.steps()) {
                if (step.action() instanceof StartBattle start) {
                    String id = start.encounterId();
                    used.add(id);
                    phases(node.key(), id, bundle.base().battle().encounter(id), result);
                }
            }
        }
        var encounters = bundle.base().battle().encounters();
        for (String id : encounters.keySet().stream().sorted().toList()) {
            if (!used.contains(id)) {
                phases("encounter/" + id, id, encounters.get(id), result);
            }
        }
        return List.copyOf(result);
    }

    private static void money(StoryIndex.Node node, Set<String> main, List<Finding> out) {
        long low = 0;
        long high = GameSession.SILVER_LIMIT;
        for (var condition : node.event().conditions()) {
            if (condition instanceof MoneyCondition bound) {
                if (bound.atLeast()) {
                    low = Math.max(low, bound.amount());
                } else {
                    high = Math.min(high, bound.amount() - 1);
                }
            }
        }
        var flags = node.writes().stream().filter(f -> f.value() && main.contains(f.id()))
            .map(StoryIndex.Flag::id).sorted().toList();
        String context = flags.isEmpty() ? "" : " 主线写入 " + flags;
        if (low > high) {
            out.add(new Finding(node.key(), "SILVER_GATE", "余额条件无解 " + low + ".." + high + context));
            return;
        }
        for (var operand : node.resourceOperands()) {
            if (operand.action() instanceof MoneyChange change) {
                if (change.gain()) {
                    credit(node.key(), operand.path(), low, high, change.amount(), context, out);
                } else if (change.amount() > high) {
                    out.add(new Finding(node.key(), "SILVER_COST", operand.path() + " 支出 " + change.amount()
                        + " 超过可用上界 " + high + context));
                }
            }
        }
        for (var step : node.steps()) {
            if (step.action() instanceof GrantLoot loot && loot.silver() > 0) {
                credit(node.key(), step.path(), low, high, loot.silver(), context, out);
            }
        }
    }

    private static void credit(String event, String path, long low, long high, long amount,
                               String context, List<Finding> out) {
        long last = GameSession.SILVER_LIMIT - amount;
        if (high > last) {
            String code = low > last ? "SILVER_BLOCKED" : "SILVER_ROOM";
            String message = low > last ? "没有可完整入账的余额" : "可领取余额上限 " + last;
            out.add(new Finding(event, code, path + " 奖励 " + amount + " 余额范围 " + low + ".." + high
                + " " + message + context));
        }
    }

    private static void phases(String event, String id, BattleContent.Encounter encounter, List<Finding> out) {
        var maxima = new HashMap<String, Integer>();
        encounter.enemies().forEach(entry -> maxima.put(entry.definition().id(), entry.definition().maxHp()));
        BattlePhase previous = null;
        long priorHp = -1;
        for (var next : encounter.phases()) {
            if (next.trigger() != BattlePhase.Trigger.CLEAR) {
                long cutoff = (long) maxima.get(next.target()) * next.percent() / 100;
                String detail = id + "/" + next.id() + " " + next.target() + " HP ≤ " + cutoff;
                if (cutoff == 0) {
                    out.add(new Finding(event, "PHASE_LETHAL_ONLY", detail + " 只能在目标倒地后满足"));
                }
                if (previous != null && previous.trigger() == BattlePhase.Trigger.ADD
                    && next.target().equals(previous.target()) && cutoff >= priorHp) {
                    out.add(new Finding(event, "PHASE_ALREADY_MET", detail + " 在 " + previous.id()
                        + " 增援确认时已满足，下一次行动后重新判定"));
                }
                priorHp = cutoff;
            }
            if (next.trigger() != BattlePhase.Trigger.ADD) {
                maxima.clear();
            }
            next.enemies().forEach(entry -> maxima.put(entry.definition().id(), entry.definition().maxHp()));
            previous = next;
        }
    }
}
