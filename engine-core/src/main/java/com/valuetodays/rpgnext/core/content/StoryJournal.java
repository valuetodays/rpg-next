package com.valuetodays.rpgnext.core.content;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Immutable definitions; existing persisted plot flags are the sole runtime source of truth.
 * Story custody never enters the spendable inventory or silver balance.
 */
public record StoryJournal(List<Item> items, List<Task> tasks, List<Migration> migrations,
                           ChapterRoute route) {
    public enum Kind { ITEM, CUSTODY }
    public enum ItemState { NOT_ACQUIRED, HELD, RELEASED }
    public enum TaskState { NOT_STARTED, ACTIVE, COMPLETE, FAILED }

    public record Item(String id, String name, Kind kind, String acquiredFlag, String releasedFlag) {
        public Item {
            requireText(id);
            requireText(name);
            java.util.Objects.requireNonNull(kind);
            requireText(acquiredFlag);
            if (releasedFlag != null && (releasedFlag.isBlank() || acquiredFlag.equals(releasedFlag))) {
                throw new IllegalArgumentException("Invalid story item release flag: " + id);
            }
        }

        public ItemState state(Map<String, Boolean> flags) {
            if (releasedFlag != null && flag(flags, releasedFlag)) {
                if (!flag(flags, acquiredFlag)) {
                    throw new IllegalArgumentException("Story item released before acquisition: " + id);
                }
                return ItemState.RELEASED;
            }
            return flag(flags, acquiredFlag) ? ItemState.HELD : ItemState.NOT_ACQUIRED;
        }
    }

    public record Step(String doneFlag, String objective) {
        public Step {
            requireText(doneFlag);
            requireText(objective);
        }
    }

    public record Task(String id, String name, boolean main, String startFlag, List<Step> steps, TaskStages plan) {
        public Task(String id, String name, boolean main, String startFlag, List<Step> steps) {
            this(id, name, main, startFlag, steps, null);
        }

        public Task {
            requireText(id);
            requireText(name);
            steps = List.copyOf(steps);
            if (plan != null && (main || !java.util.Objects.equals(startFlag, plan.start())
                || !steps.stream().map(Step::doneFlag).toList().equals(
                    plan.stages().stream().flatMap(stage -> stage.flags().stream()).toList()))) {
                throw new IllegalArgumentException("Invalid staged side task: " + id);
            }
            if (steps.isEmpty() || steps.stream().map(Step::doneFlag).distinct().count() != steps.size()
                || (startFlag != null && (startFlag.isBlank() || steps.stream().anyMatch(s -> s.doneFlag().equals(startFlag))))) {
                throw new IllegalArgumentException("Invalid task steps: " + id);
            }
        }

        public int stageCount() {
            return plan == null ? steps.size() : plan.stages().size();
        }

        public int activeStage(Map<String, Boolean> flags) {
            if (plan != null) {
                return plan.view(flags).stage();
            }
            if (view(flags).state() != TaskState.ACTIVE) {
                return 0;
            }
            return 1 + (int) steps.stream().filter(s -> flag(flags, s.doneFlag())).count();
        }

        public List<Step> pending(Map<String, Boolean> flags) {
            if (plan == null) {
                int current = activeStage(flags);
                return current == 0 ? List.of() : List.of(steps.get(current - 1));
            }
            var pending = Set.copyOf(plan.view(flags).pending());
            return steps.stream().filter(s -> pending.contains(s.doneFlag())).toList();
        }

        public TaskView view(Map<String, Boolean> flags) {
            if (plan != null) {
                var status = plan.view(flags);
                String objective = "";
                if (status.stage() > 0) {
                    var rule = plan.stages().get(status.stage() - 1).rule();
                    String prefix = switch (rule) {
                        case ALL -> "";
                        case ANY -> "任选其一：";
                        case ONE -> "仅选其一：";
                    };
                    objective = prefix + pending(flags).stream().map(Step::objective)
                        .collect(java.util.stream.Collectors.joining(" / "));
                }
                return new TaskView(id, name, main, TaskState.valueOf(status.state().name()), objective);
            }
            if (startFlag != null && !flag(flags, startFlag)) {
                if (steps.stream().anyMatch(s -> flag(flags, s.doneFlag()))) {
                    throw new IllegalArgumentException("Task progressed before start: " + id);
                }
                return new TaskView(id, name, main, TaskState.NOT_STARTED, "");
            }
            int next = 0;
            while (next < steps.size() && flag(flags, steps.get(next).doneFlag())) {
                next++;
            }
            for (int i = next + 1; i < steps.size(); i++) {
                if (flag(flags, steps.get(i).doneFlag())) {
                    throw new IllegalArgumentException("Task skipped a prerequisite: " + id);
                }
            }
            if (next == steps.size()) {
                return new TaskView(id, name, main, TaskState.COMPLETE, "");
            }
            return new TaskView(id, name, main, TaskState.ACTIVE, steps.get(next).objective());
        }
    }

    public record TaskView(String id, String name, boolean main, TaskState state, String objective) {}

    /** Only fill a missing flag in an older save, never override an explicit value. */
    public record Migration(String source, String target) {
        public Migration {
            requireText(source);
            requireText(target);
            if (source.equals(target)) {
                throw new IllegalArgumentException("Self migration");
            }
        }
    }

    public StoryJournal(List<Item> items, List<Task> tasks) {
        this(items, tasks, List.of());
    }

    public StoryJournal(List<Item> items, List<Task> tasks, List<Migration> migrations) {
        this(items, tasks, migrations, ChapterRoute.single());
    }

    public StoryJournal {
        route.validateTasks(tasks);
        items = List.copyOf(items);
        tasks = List.copyOf(tasks);
        migrations = List.copyOf(migrations);
        var reserved = new HashSet<String>();
        for (var item : items) {
            reserved.add(item.acquiredFlag());
            reserved.add(item.releasedFlag());
        }
        for (var migration : migrations) {
            reserved.add(migration.source());
            reserved.add(migration.target());
        }
        for (var task : tasks) {
            if (task.plan() == null) {
                reserved.add(task.startFlag());
                task.steps().forEach(s -> reserved.add(s.doneFlag()));
            }
        }
        for (var task : tasks) {
            if (task.plan() != null) {
                for (String key : task.plan().owned()) {
                    if (!reserved.add(key)) {
                        throw new IllegalArgumentException("Shared staged task flag: " + key);
                    }
                }
            }
        }
        if (migrations.stream().map(Migration::target).distinct().count() != migrations.size()) {
            throw new IllegalArgumentException("Duplicate migration target");
        }
        if (items.stream().map(Item::id).distinct().count() != items.size()
            || tasks.stream().map(Task::id).distinct().count() != tasks.size()) {
            throw new IllegalArgumentException("Duplicate story ID or invalid main task count");
        }
    }

    public static StoryJournal empty() {
        return new StoryJournal(List.of(), List.of());
    }

    void validateObstacleFlags(Set<String> obstacleFlags) {
        for (var item : items) {
            if (obstacleFlags.contains(item.acquiredFlag())
                || item.releasedFlag() != null && obstacleFlags.contains(item.releasedFlag())) {
                throw new IllegalArgumentException("Obstacle flag cannot control story item: " + item.id());
            }
        }
        for (var task : tasks) {
            if (task.plan() != null && !java.util.Collections.disjoint(task.plan().owned(), obstacleFlags)) {
                throw new IllegalArgumentException("Obstacle flag in staged task: " + task.id());
            }
            if (task.startFlag() != null && obstacleFlags.contains(task.startFlag())
                || task.steps().stream().anyMatch(step -> obstacleFlags.contains(step.doneFlag()))) {
                throw new IllegalArgumentException("Obstacle flag cannot control task: " + task.id());
            }
        }
        for (var migration : migrations) {
            if (obstacleFlags.contains(migration.source()) || obstacleFlags.contains(migration.target())) {
                throw new IllegalArgumentException("Obstacle flag cannot participate in migration");
            }
        }
    }

    public void validateReferences(Set<String> declaredFlags) {
        var required = new HashSet<String>();
        for (var item : items) {
            required.add(item.acquiredFlag());
            if (item.releasedFlag() != null) {
                required.add(item.releasedFlag());
            }
        }
        for (var task : tasks) {
            if (task.startFlag() != null) {
                required.add(task.startFlag());
            }
            if (task.plan() != null) {
                required.addAll(task.plan().owned());
            }
            task.steps().forEach(step -> required.add(step.doneFlag()));
        }
        for (var migration : migrations) {
            required.add(migration.source());
            required.add(migration.target());
        }
        required.removeAll(declaredFlags);
        if (!required.isEmpty()) {
            throw new IllegalArgumentException("Unknown story flags: " + required);
        }
    }

    public Map<String, Boolean> migrate(Map<String, Boolean> flags) {
        var result = new java.util.HashMap<>(flags);
        for (var migration : migrations) {
            if (flag(flags, migration.source())) {
                result.putIfAbsent(migration.target(), true);
            }
        }
        return Map.copyOf(result);
    }

    public void validateState(Map<String, Boolean> flags) {
        items.forEach(item -> item.state(flags));
        tasks.forEach(task -> task.view(flags));
    }

    public List<Item> held(Map<String, Boolean> flags) {
        return items.stream().filter(item -> item.state(flags) == ItemState.HELD).toList();
    }

    public List<TaskView> taskViews(Map<String, Boolean> flags) {
        return tasks.stream().map(task -> task.view(flags)).toList();
    }

    private static boolean flag(Map<String, Boolean> flags, String id) {
        return flags.getOrDefault(id, false);
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing story definition text");
        }
    }
}
