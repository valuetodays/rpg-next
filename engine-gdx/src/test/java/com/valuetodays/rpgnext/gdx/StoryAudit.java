package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.StoryStateCondition;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static com.valuetodays.rpgnext.gdx.StoryIndex.*;

/** Only contradictions proven from a single conjunction block the developer check. */
final class StoryAudit {
    record Finding(String event, String code, String detail) {}

    static List<Finding> check(StoryContentBundle bundle, StoryIndex index) {
        var items = bundle.base().inventory();
        var available = new HashSet<>(items.initial().counts().keySet());
        items.shops().values().forEach(shop -> available.addAll(shop.prices().keySet()));
        items.drops().values().forEach(drop -> available.addAll(drop.keySet()));
        var knownReads = new HashSet<>(bundle.chapter().catalog().obstacleFlags());
        var producers = new HashSet<Flag>();
        var journal = bundle.chapter().journal();
        journal.items().forEach(item -> {
            knownReads.add(item.acquiredFlag());
            knownReads.add(item.releasedFlag());
        });
        journal.tasks().forEach(task -> {
            knownReads.add(task.startFlag());
            if (task.plan() != null && task.plan().failure() != null) {
                knownReads.add(task.plan().failure());
            }
            task.steps().forEach(step -> knownReads.add(step.doneFlag()));
        });
        knownReads.add(bundle.base().ending().flag());
        for (var map : bundle.chapter().catalog().maps().values()) {
            map.npcPresence().values().forEach(list -> list.forEach(flag -> knownReads.add(flag.flagId())));
        }
        for (var n : index.nodes().values()) {
            validate(n);
            n.possibleFlags().forEach(flag -> knownReads.add(flag.id()));
            n.branchFlags().forEach(flag -> knownReads.add(flag.id()));
            n.needs().forEach(flag -> knownReads.add(flag.id()));
            n.guards().forEach(flag -> knownReads.add(flag.id()));
            producers.addAll(n.writes());
            for (var step : n.steps()) {
                if (step.action() instanceof GrantLoot loot) {
                    available.addAll(loot.items().keySet());
                }
            }
            for (var operand : n.resourceOperands()) {
                if (operand.action() instanceof ItemChange item && item.gain()) {
                    available.add(item.itemId());
                }
            }
        }

        var result = new ArrayList<Finding>();
        for (var map : bundle.chapter().catalog().maps().values()) {
            for (var group : map.obstacleGroups()) {
                if (!group.blockedWhen() && !producers.contains(new StoryIndex.Flag(group.flag(), true))) {
                    result.add(new Finding(map.id() + "/" + group.id(), "NO_OPENER",
                        "初始关闭且缺少开启动作 " + group.flag()));
                }
            }
        }
        var graph = new HashMap<String, Set<String>>();
        for (var edge : index.links()) {
            // A counter has an initial value. Its writer is not a prerequisite for reading it.
            if (edge.via().startsWith("整数变量 ") || edge.via().startsWith("任务状态 ")
                || edge.via().startsWith("对白分支 ") || edge.via().startsWith("武学可能来源 ")
                || edge.via().startsWith("资源可能来源 ")) {
                continue;
            }
            graph.computeIfAbsent(edge.from(), ignored -> new HashSet<>()).add(edge.to());
        }
        for (var n : index.nodes().values()) {
            var e = n.event();
            var map = bundle.chapter().catalog().map(n.map());
            var schema = bundle.chapter().catalog().variables();
            for (var read : n.variableReads()) {
                var def = schema.require(read.id());
                if (read.comparison().constant(def, read.threshold())) {
                    result.add(new Finding(n.key(), "CONSTANT", read + " 在声明区间恒为 "
                        + read.comparison().test(def.initial(), read.threshold())));
                }
            }
            for (var branch : n.conditionalBranches()) {
                for (var atom : branch.option().when().expression().atoms().toList()) {
                    if (atom.condition() instanceof VariableCondition read) {
                        var def = schema.require(read.id());
                        if (read.comparison().constant(def, read.threshold())) {
                            result.add(new Finding(n.key(), "CHOICE_CONSTANT", branch.path() + " " + read
                                + " 在声明区间恒为 " + read.comparison().test(def.initial(), read.threshold())));
                        }
                    }
                }
            }
            var reads = new HashSet<>(n.needs());
            reads.addAll(n.guards());
            for (var flag : reads) {
                if (flag.value() && !producers.contains(flag)) {
                    result.add(new Finding(n.key(), "SOURCE", "本章无明确写入来源 " + flag));
                }
            }
            for (var flag : n.writes()) {
                if (!knownReads.contains(flag.id())) {
                    result.add(new Finding(n.key(), "UNUSED", "事件、任务和在场条件未读 " + flag.id()));
                }
            }
            for (var condition : e.conditions()) {
                String required = switch (condition) {
                    case HeroEquipmentCondition c -> c.itemId();
                    case ItemCondition c when c.atLeast() -> c.itemId();
                    default -> null;
                };
                if (required != null && !available.contains(required)) {
                    result.add(new Finding(n.key(), "ITEM", "未见初始、商店、掉落或事件来源 " + required));
                }
            }
            for (var operand : n.resourceOperands()) {
                if (operand.transaction() && operand.action() instanceof ItemChange item && !item.gain()
                    && !available.contains(item.itemId())) {
                    result.add(new Finding(n.key(), "ITEM", operand.path() + " 费用未见初始、商店、掉落或事件来源 " + item.itemId()));
                }
            }
            for (var trigger : e.triggers()) {
                if (trigger instanceof ActorInteraction a) {
                    for (var present : map.npcPresence().getOrDefault(a.actorId(), List.of())) {
                        if (n.needs().contains(new Flag(present.flagId(), !present.expected()))) {
                            result.add(new Finding(n.key(), "NPC", a.actorId() + " 在场条件相反 " + present.flagId()));
                        }
                    }
                }
                for (var other : map.events()) {
                    if (other.id().compareTo(e.id()) > 0 && e.priority() == other.priority()
                        && other.triggers().contains(trigger)
                        && Set.copyOf(e.conditions()).equals(Set.copyOf(other.conditions()))) {
                        result.add(new Finding(n.key(), "PRIORITY", "同触发、条件和优先级 " + other.id()));
                    }
                }
            }
            if (e.repeat() != Repeat.ONCE && n.steps().stream().anyMatch(step -> reward(step.action()))) {
                result.add(new Finding(n.key(), "REWARD", "检查奖励能否重复领取 " + e.repeat()));
            }
            if (cycles(graph, n.key())) {
                result.add(new Finding(n.key(), "CYCLE", "存在可能的循环依赖，请核对替代入口"));
            }
        }
        for (var task : journal.tasks()) {
            if (task.plan() != null) {
                checkProgress(task, index, result);
            }
            for (var step : task.steps()) {
                if (!producers.contains(new Flag(step.doneFlag(), true))) {
                    result.add(new Finding("task/" + task.id(), "FOLLOWUP", "本章未见完成步骤的写入 " + step.doneFlag()));
                }
            }
        }
        return List.copyOf(result);
    }

    // Follow only declared, fully guarded task transitions. Other game conditions may narrow these paths.
    private static void checkProgress(com.valuetodays.rpgnext.core.content.StoryJournal.Task task,
                                      StoryIndex index, List<Finding> result) {
        var keys = new HashSet<String>();
        task.steps().forEach(step -> keys.add(step.doneFlag()));
        if (task.startFlag() != null) {
            keys.add(task.startFlag());
        }
        if (task.plan().failure() != null) {
            keys.add(task.plan().failure());
        }
        var sources = new java.util.TreeMap<String, Set<String>>();
        var outgoing = new HashMap<Set<String>, List<Set<String>>>();
        for (var node : index.nodes().values()) {
            if (!(node.event().actions().getLast() instanceof CommitFlags commit)
                || java.util.Collections.disjoint(keys, commit.updates().keySet())) {
                continue;
            }
            var before = new HashSet<>(keys);
            before.removeIf(key -> !commit.expected().get(key));
            sources.put(node.key(), before);
            var after = new HashSet<>(before);
            after.addAll(commit.updates().keySet());
            outgoing.computeIfAbsent(before, ignored -> new ArrayList<>()).add(after);
        }
        var queue = new ArrayDeque<Set<String>>();
        var seen = new HashSet<Set<String>>();
        queue.add(Set.of());
        while (!queue.isEmpty()) {
            var current = queue.remove();
            if (!seen.add(current)) {
                continue;
            }
            var flags = new HashMap<String, Boolean>();
            current.forEach(key -> flags.put(key, true));
            var next = outgoing.getOrDefault(current, List.of());
            if (task.activeStage(flags) > 0 && next.stream().noneMatch(s -> task.plan().failure() == null || !s.contains(task.plan().failure()))) {
                result.add(new Finding("task/" + task.id(), "NO_PROGRESS",
                    "当前任务状态缺少非失败推进事件 " + new java.util.TreeSet<>(current)));
            }
            queue.addAll(next);
        }
        for (var source : sources.entrySet()) {
            if (!seen.contains(source.getValue())) {
                result.add(new Finding(source.getKey(), "UNREACHABLE_TASK_WRITER",
                    "任务 " + task.id() + " 无法到达写入前置状态 " + new java.util.TreeSet<>(source.getValue())));
            }
        }
    }

    static boolean cycles(Map<String, Set<String>> graph, String origin) {
        var queue = new ArrayDeque<>(graph.getOrDefault(origin, Set.of()));
        var seen = new HashSet<String>();
        while (!queue.isEmpty()) {
            String next = queue.removeFirst();
            if (origin.equals(next)) {
                return true;
            }
            if (seen.add(next)) {
                queue.addAll(graph.getOrDefault(next, Set.of()));
            }
        }
        return false;
    }

    private static boolean reward(Action action) {
        if (action instanceof ResourceTransaction tx) {
            return tx.spec().operations().stream().anyMatch(StoryAudit::reward);
        }
        return action instanceof GrantLoot || action instanceof ExperienceGain || action instanceof AttributeGain || action instanceof LearnSkill
            || action instanceof MoneyChange m && m.gain() || action instanceof ItemChange i && i.gain();
    }

    static void validate(Node n) {
        var lower = new HashMap<String, Long>();
        var upper = new HashMap<String, Long>();
        var states = new HashMap<String, Boolean>();
        for (var f : n.needs()) {
            require(states, n.key(), "flag/" + f.id(), f.value());
        }
        for (var c : n.event().conditions()) {
            switch (c) {
                case FlagCondition f -> require(states, n.key(), "flag/" + f.flagId(), f.expected());
                case PartyMemberCondition p -> require(states, n.key(), "party/" + p.characterId(), p.expected());
                case ItemCondition i -> bound(lower, upper, "bag/" + i.itemId(), i.atLeast(), i.quantity());
                case MoneyCondition m -> bound(lower, upper, "silver", m.atLeast(), m.amount());
                case StoryStateCondition.CharacterCondition state -> {
                    require(states, n.key(), "party/" + state.characterId(), true);
                    switch (state.kind()) {
                        case LEVEL_AT_LEAST -> bound(lower, upper, "level/" + state.characterId(), true, state.threshold());
                        case LEVEL_BELOW -> {
                            bound(lower, upper, "level/" + state.characterId(), true, 1);
                            bound(lower, upper, "level/" + state.characterId(), false, state.threshold());
                        }
                        case ALIVE -> require(states, n.key(), "alive/" + state.characterId(), true);
                        case FALLEN -> require(states, n.key(), "alive/" + state.characterId(), false);
                        case POISON -> { }
                    }
                }
                case StoryStateCondition.SkillCondition state -> require(states, n.key(), "party/" + state.characterId(), true);
                case StoryStateCondition.LeaderCondition state -> require(states, n.key(), "party/" + state.characterId(), true);
                default -> { }
            }
        }
        for (String id : upper.keySet()) {
            if (lower.getOrDefault(id, 0L) >= upper.get(id)) {
                throw new IllegalArgumentException(n.key() + " empty interval " + id);
            }
        }
    }

    private static void bound(Map<String, Long> lower, Map<String, Long> upper, String id, boolean min, long value) {
        if (min) {
            lower.merge(id, value, Math::max);
        } else {
            upper.merge(id, value, Math::min);
        }
    }

    private static void require(Map<String, Boolean> states, String key, String id, boolean value) {
        var old = states.putIfAbsent(id, value);
        if (old != null && old != value) {
            throw new IllegalArgumentException(key + " contradictory " + id);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 2) {
            throw new IllegalArgumentException("Expected [content-pack or -] [search]");
        }
        Path path = args.length == 0 || args[0].equals("-") ? null : Path.of(args[0]);
        var bundle = StoryContentBundle.load(path);
        var index = StoryIndex.from(bundle);
        var warnings = check(bundle, index);
        System.out.println("STORY_AUDIT revision=" + bundle.manifest().revision() + " events=" + index.nodes().size()
            + " links=" + index.links().size() + " warnings=" + warnings.size());
        if (args.length == 2) {
            for (var n : index.nodes().values()) {
                if (n.searchText().contains(args[1])) {
                    System.out.println(n.searchText());
                    System.out.println("  IN " + index.incoming(n.key()));
                    System.out.println("  OUT " + index.outgoing(n.key()));
                }
            }
        }
        warnings.forEach(System.out::println);
        var battleRisks = StoryBattleRisk.check(bundle, index);
        System.out.println("STORY_BATTLE_RISK count=" + battleRisks.size());
        battleRisks.forEach(System.out::println);
        var risks = StoryAccess.check(bundle, index);
        System.out.println("STORY_ACCESS risks=" + risks.size());
        if (!bundle.chapter().catalog().obstacleFlags().isEmpty()) {
            System.out.println("STATIC_POTENTIAL 静态通路未模拟动态障碍，请用 scan 复核当前状态");
        }
        risks.forEach(System.out::println);
    }
}
