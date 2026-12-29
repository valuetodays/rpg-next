package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.ConditionExpression;
import com.valuetodays.rpgnext.core.event.StoryStateCondition;
import com.valuetodays.rpgnext.core.content.StoryJournal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Same parsed definitions as the game. No execution or guessed Chinese name bindings. */
record StoryIndex(Map<String, Node> nodes, List<Link> links) {
    record Step(String path, Action action) {}
    /** Operands are data inside one scheduled step, never separate executable steps. */
    record ResourceOperand(String path, ResourceChange action, boolean transaction) {
        String description() {
            return switch (action) {
                case MoneyChange m -> (m.gain() ? "GAIN_MONEY " : "SPEND_MONEY ") + m.amount();
                case ItemChange i -> (i.gain() ? "GAIN_ITEM " : "TAKE_ITEM ") + i.itemId() + " " + i.quantity();
                case LearnSkill l -> "LEARN_SKILL " + l.target() + " " + l.skillId();
                default -> action.toString();
            };
        }
    }

    static List<ResourceOperand> resourceOperands(Step step) {
        if (step.action() instanceof ResourceTransaction tx) {
            var result = new ArrayList<ResourceOperand>();
            int i = 0;
            for (var action : tx.spec().operations()) {
                result.add(new ResourceOperand(step.path() + ".operation." + (++i), action, true));
            }
            return List.copyOf(result);
        }
        if (step.action() instanceof ResourceChange action) {
            return List.of(new ResourceOperand(step.path(), action, false));
        }
        return List.of();
    }
    record Flag(String id, boolean value) {
        @Override public String toString() { return id + "=" + value; }
    }
    record Link(String from, String to, String via) {}
    record Branch(String path, DialogueOption option) {}
    record Node(String map, EventDefinition event, List<Step> steps, List<String> actors,
                List<Flag> needs, List<Flag> guards, List<Flag> writes) {
        String key() { return map + "/" + event.id(); }

        Set<Flag> possibleFlags() {
            var result = new LinkedHashSet<Flag>();
            for (var c : event.conditions()) {
                if (c instanceof When w) {
                    result.addAll(flags(w.expression(), true, false));
                }
            }
            result.removeAll(needs);
            return result;
        }

        List<Branch> conditionalBranches() {
            var branches = new ArrayList<Branch>();
            for (var step : steps) {
                if (step.action() instanceof DialogueChoice choice) {
                    for (var option : choice.options()) {
                        if (option.when() != null) {
                            branches.add(new Branch(step.path() + "." + option.id(), option));
                        }
                    }
                }
            }
            return List.copyOf(branches);
        }

        Set<Flag> branchFlags() {
            var result = new LinkedHashSet<Flag>();
            for (var branch : conditionalBranches()) {
                result.addAll(flags(branch.option().when().expression(), true, false));
            }
            return result;
        }

        List<VariableCondition> variableReads() {
            var reads = new ArrayList<VariableCondition>();
            event.validateConditions(c -> {
                if (c instanceof VariableCondition v) {
                    reads.add(v);
                }
            });
            return List.copyOf(reads);
        }

        List<ResourceOperand> resourceOperands() {
            return steps.stream().flatMap(step -> StoryIndex.resourceOperands(step).stream()).toList();
        }

        List<ChangeVariable> variableWrites() {
            return steps.stream().map(Step::action).filter(ChangeVariable.class::isInstance)
                .map(ChangeVariable.class::cast).toList();
        }

        String searchText() {
            return key() + " " + actors + " " + event.triggers() + " " + event.conditions()
                + " " + needs + " " + guards + " " + writes + " " + steps;
        }
    }

    static StoryIndex from(StoryContentBundle bundle) {
        var nodes = new LinkedHashMap<String, Node>();
        for (EventMap map : new TreeMap<>(bundle.chapter().catalog().maps()).values()) {
            for (var e : map.events()) {
                var node = describe(map.id(), e, map);
                if (nodes.putIfAbsent(node.key(), node) != null) {
                    throw new IllegalArgumentException("Duplicate event key " + node.key());
                }
            }
        }
        var tasks = bundle.chapter().journal().tasks().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
            StoryJournal.Task::id, task -> task));
        return new StoryIndex(Collections.unmodifiableMap(nodes), dependencies(nodes, tasks));
    }

    // De Morgan pushes negation down without constructing a disjunctive normal form.
    private static Set<Flag> flags(ConditionExpression expr, boolean desired, boolean required) {
        var result = new LinkedHashSet<Flag>();
        switch (expr) {
            case ConditionExpression.Atom a -> {
                if (a.condition() instanceof FlagCondition f) {
                    result.add(new Flag(f.flagId(), desired == f.expected()));
                }
            }
            case ConditionExpression.Not n -> result.addAll(flags(n.operand(), !desired, required));
            case ConditionExpression.Binary b -> {
                result.addAll(flags(b.left(), desired, required));
                var right = flags(b.right(), desired, required);
                if (required && (b.operator() == ConditionExpression.Operator.AND) != desired) {
                    result.retainAll(right);
                } else {
                    result.addAll(right);
                }
            }
        }
        return result;
    }

    static Node describe(String map, EventDefinition event) {
        return describe(map, event, null);
    }

    private static Node describe(String map, EventDefinition event, EventMap definition) {
        var actors = new LinkedHashSet<String>();
        var needs = new LinkedHashSet<Flag>();
        var guards = new LinkedHashSet<Flag>();
        var writes = new LinkedHashSet<Flag>();
        var steps = new ArrayList<Step>();
        for (var trigger : event.triggers()) {
            if (trigger instanceof ActorInteraction a) {
                actors.add(a.actorId());
            }
        }
        for (var condition : event.conditions()) {
            if (condition instanceof When w) {
                needs.addAll(flags(w.expression(), true, true));
                w.expression().atoms().forEach(a -> {
                    if (a.condition() instanceof PartyMemberCondition member) {
                        actors.add(member.characterId());
                    }
                });
            } else if (condition instanceof FlagCondition flag) {
                needs.add(new Flag(flag.flagId(), flag.expected()));
            } else if (condition instanceof PartyMemberCondition member) {
                actors.add(member.characterId());
            }
        }
        event.validateConditions(condition -> {
            if (condition instanceof StoryStateCondition.CharacterCondition c) {
                actors.add(c.characterId());
            } else if (condition instanceof StoryStateCondition.SkillCondition c) {
                actors.add(c.characterId());
            } else if (condition instanceof StoryStateCondition.LeaderCondition c) {
                actors.add(c.characterId());
            }
        });
        event.validateOptionConditions(condition -> {
            switch (condition) {
                case PartyMemberCondition c -> actors.add(c.characterId());
                case StoryStateCondition.CharacterCondition c -> actors.add(c.characterId());
                case StoryStateCondition.SkillCondition c -> actors.add(c.characterId());
                case StoryStateCondition.LeaderCondition c -> actors.add(c.characterId());
                default -> { }
            }
        });
        flatten(event.actions(), "", steps);
        for (var step : steps) {
            var action = step.action();
            var commit = guardedTransition(action);
            if (commit != null) {
                new TreeMap<>(commit.expected()).forEach((id, value) -> guards.add(new Flag(id, value)));
                new TreeMap<>(commit.updates()).forEach((id, value) -> writes.add(new Flag(id, value)));
            }
            if (action instanceof SetObstacle change && definition != null) {
                var group = definition.dynamicObstacles().group(change.obstacleId());
                writes.add(new Flag(group.flag(), change.blocked() == group.blockedWhen()));
            }
            if (action instanceof SetFlag flag) {
                writes.add(new Flag(flag.flagId(), flag.value()));
            }
            switch (action) {
                case Say say -> {
                    actors.add(say.portraitActor());
                    actors.addAll(say.gaze());
                }
                case CrossNpc a -> actors.add(a.identity());
                case SpawnActor a -> actors.add(a.actorId());
                case DespawnActor a -> actors.add(a.actorId());
                case EnterCompanion a -> actors.add(a.actorId());
                case FaceActor a -> actors.add(a.actorId());
                case MoveActor a -> actors.add(a.actorId());
                case WalkTo a -> actors.add(a.actorId());
                case PlayAnimation a -> actors.add(a.actorId());
                case PlayEffect a -> actors.add(a.actorId());
                case PoseActor a -> actors.add(a.actorId());
                case FocusCamera a -> actors.add(a.actorId());
                case SetMapLeader a -> actors.add(a.target());
                case LearnSkill a -> actors.add(a.target());
                case ResourceTransaction a -> a.spec().operations().stream().filter(LearnSkill.class::isInstance)
                    .map(LearnSkill.class::cast).forEach(learn -> actors.add(learn.target()));
                case StartBattle a -> actors.addAll(a.excluded());
                default -> { }
            }
        }
        actors.remove(null);
        return new Node(map, event, List.copyOf(steps), List.copyOf(actors),
            List.copyOf(needs), List.copyOf(guards), List.copyOf(writes));
    }

    private static void flatten(List<Action> actions, String prefix, List<Step> steps) {
        int i = 0;
        for (var action : actions) {
            String path = prefix + (++i);
            steps.add(new Step(path, action));
            if (action instanceof DialogueChoice choice) {
                for (var option : choice.options()) {
                    flatten(option.actions(), path + "." + option.id() + ".", steps);
                }
            } else if (action instanceof Parallel group) {
                flatten(group.steps().stream().map(ParallelStep::action).toList(), path + ".parallel.", steps);
            }
        }
    }

    static List<Link> dependencies(Map<String, Node> nodes) {
        return dependencies(nodes, Map.of());
    }

    private static List<Link> dependencies(Map<String, Node> nodes, Map<String, StoryJournal.Task> tasks) {
        var variableSources = new LinkedHashMap<String, List<String>>();
        var skillSources = new LinkedHashMap<StoryStateCondition.SkillCondition, List<String>>();
        var writers = new LinkedHashMap<Flag, List<String>>();
        var resourceSources = new LinkedHashMap<String, List<String>>();
        var transactionSources = new LinkedHashMap<String, List<String>>();
        for (var node : nodes.values()) {
            for (var operand : node.resourceOperands()) {
                if (operand.action() instanceof LearnSkill learn) {
                    var skill = new StoryStateCondition.SkillCondition(learn.target(), learn.skillId());
                    skillSources.computeIfAbsent(skill, ignored -> new ArrayList<>()).add(node.key());
                }
                String key = resourceKey(operand.action(), true);
                if (key != null) {
                    resourceSources.computeIfAbsent(key, ignored -> new ArrayList<>()).add(node.key());
                    if (operand.transaction()) {
                        transactionSources.computeIfAbsent(key, ignored -> new ArrayList<>()).add(node.key());
                    }
                }
            }
            for (var step : node.steps()) {
                if (step.action() instanceof GrantLoot loot) {
                    if (loot.silver() > 0) {
                        resourceSources.computeIfAbsent("silver", ignored -> new ArrayList<>()).add(node.key());
                    }
                    loot.items().keySet().forEach(id ->
                        resourceSources.computeIfAbsent("item/" + id, ignored -> new ArrayList<>()).add(node.key()));
                }
            }
            for (var write : node.variableWrites()) {
                variableSources.computeIfAbsent(write.change().id(), ignored -> new ArrayList<>()).add(node.key());
            }
            for (var flag : node.writes()) {
                writers.computeIfAbsent(flag, ignored -> new ArrayList<>()).add(node.key());
            }
        }
        var edges = new LinkedHashSet<Link>();
        for (var node : nodes.values()) {
            node.event().validateConditions(condition -> {
                if (condition instanceof StoryStateCondition.SkillCondition skill) {
                    connectSkill(skillSources, edges, node, skill, "武学可能来源 ");
                }
                connectResource(transactionSources, edges, node, conditionResource(condition), "");
                String taskId = switch (condition) {
                    case StoryStateCondition.TaskStateCondition c -> c.taskId();
                    case StoryStateCondition.TaskStageCondition c -> c.taskId();
                    default -> null;
                };
                var task = taskId == null ? null : tasks.get(taskId);
                if (task != null) {
                    var observed = new LinkedHashSet<String>();
                    if (task.startFlag() != null) {
                        observed.add(task.startFlag());
                    }
                    task.steps().forEach(step -> observed.add(step.doneFlag()));
                    if (task.plan() != null && task.plan().failure() != null) {
                        observed.add(task.plan().failure());
                    }
                    for (String flag : observed) {
                        connect(writers, edges, node, new Flag(flag, true), "任务状态 " + taskId + " ");
                        connect(writers, edges, node, new Flag(flag, false), "任务状态 " + taskId + " ");
                    }
                }
            });
            for (var branch : node.conditionalBranches()) {
                String prefix = "对白分支 " + branch.path() + " ";
                var expression = branch.option().when().expression();
                for (var flag : flags(expression, true, false)) {
                    connect(writers, edges, node, flag, prefix);
                }
                for (var atom : expression.atoms().toList()) {
                    var condition = atom.condition();
                    if (condition instanceof VariableCondition v) {
                        for (String from : variableSources.getOrDefault(v.id(), List.of())) {
                            edges.add(new Link(from, node.key(), prefix + "整数变量 " + v.id()));
                        }
                    }
                    if (condition instanceof StoryStateCondition.SkillCondition skill) {
                        connectSkill(skillSources, edges, node, skill, prefix + "武学可能来源 ");
                    }
                    connectResource(transactionSources, edges, node, conditionResource(condition), prefix);
                    String taskId = switch (condition) {
                        case StoryStateCondition.TaskStateCondition c -> c.taskId();
                        case StoryStateCondition.TaskStageCondition c -> c.taskId();
                        default -> null;
                    };
                    var task = taskId == null ? null : tasks.get(taskId);
                    if (task != null) {
                        var observed = new LinkedHashSet<String>();
                        if (task.startFlag() != null) {
                            observed.add(task.startFlag());
                        }
                        task.steps().forEach(step -> observed.add(step.doneFlag()));
                        for (String flag : observed) {
                            connect(writers, edges, node, new Flag(flag, true), prefix + "任务状态 " + taskId + " ");
                            connect(writers, edges, node, new Flag(flag, false), prefix + "任务状态 " + taskId + " ");
                        }
                    }
                }
            }
            for (var operand : node.resourceOperands()) {
                if (operand.transaction()) {
                    connectResource(resourceSources, edges, node, resourceKey(operand.action(), false),
                        operand.path() + " ");
                }
            }
            for (var read : node.variableReads()) {
                for (var from : variableSources.getOrDefault(read.id(), List.of())) {
                    edges.add(new Link(from, node.key(), "整数变量 " + read.id()));
                }
            }
            for (var flag : node.needs()) {
                connect(writers, edges, node, flag, "条件 ");
            }
            for (var flag : node.possibleFlags()) {
                connect(writers, edges, node, flag, "候选分支 ");
            }
            for (var flag : node.guards()) {
                connect(writers, edges, node, flag, "提交校验 ");
            }
            for (var step : node.steps()) {
                if (step.action() instanceof TransferMap move && move.nextEvent() != null) {
                    String destination = move.mapId() + "/" + move.nextEvent();
                    if (!nodes.containsKey(destination)) {
                        throw new IllegalArgumentException(node.key() + " missing continuation " + destination);
                    }
                    edges.add(new Link(node.key(), destination, "剧情续接"));
                }
            }
        }
        return List.copyOf(edges);
    }

    private static String resourceKey(ResourceChange action, boolean gain) {
        return switch (action) {
            case MoneyChange m when m.gain() == gain -> "silver";
            case ItemChange i when i.gain() == gain -> "item/" + i.itemId();
            default -> null;
        };
    }

    private static String conditionResource(Condition condition) {
        return switch (condition) {
            case MoneyCondition m when m.atLeast() -> "silver";
            case ItemCondition i when i.atLeast() -> "item/" + i.itemId();
            case HeroEquipmentCondition i -> "item/" + i.itemId();
            default -> null;
        };
    }

    private static void connectResource(Map<String, List<String>> sources, Set<Link> edges, Node node,
                                        String key, String detail) {
        if (key == null) {
            return;
        }
        for (String from : sources.getOrDefault(key, List.of())) {
            if (!from.equals(node.key())) {
                edges.add(new Link(from, node.key(), ("资源可能来源 " + key + " " + detail).stripTrailing()));
            }
        }
    }

    private static void connectSkill(Map<StoryStateCondition.SkillCondition, List<String>> sources, Set<Link> edges,
                                     Node node, StoryStateCondition.SkillCondition skill, String prefix) {
        for (String from : sources.getOrDefault(skill, List.of())) {
            edges.add(new Link(from, node.key(), prefix + skill));
        }
    }

    private static void connect(Map<Flag, List<String>> writers, Set<Link> edges, Node node,
                                Flag flag, String kind) {
        for (String from : writers.getOrDefault(flag, List.of())) {
            edges.add(new Link(from, node.key(), kind + flag));
        }
    }

    List<Link> incoming(String key) { return links.stream().filter(e -> e.to().equals(key)).toList(); }
    List<Link> outgoing(String key) { return links.stream().filter(e -> e.from().equals(key)).toList(); }
}
