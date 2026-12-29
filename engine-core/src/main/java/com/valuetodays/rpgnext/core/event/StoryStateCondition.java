package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.content.StoryJournal;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.ConditionExpression.Truth;

/** Read-only map-story conditions. No new persistent state, and no combat-local effects. */
public sealed interface StoryStateCondition extends EventDefinition.Condition {
    enum Kind { LEVEL_AT_LEAST, LEVEL_BELOW, ALIVE, FALLEN, POISON }

    record CharacterCondition(String characterId, Kind kind, int threshold) implements StoryStateCondition {
        public CharacterCondition {
            requireCharacter(characterId);
            Objects.requireNonNull(kind);
            boolean level = kind == Kind.LEVEL_AT_LEAST || kind == Kind.LEVEL_BELOW;
            if (level ? threshold < 1 : threshold != 0) {
                throw new IllegalArgumentException("Invalid character condition threshold");
            }
        }
    }

    record SkillCondition(String characterId, String skillId) implements StoryStateCondition {
        public SkillCondition {
            requireCharacter(characterId);
            EventDefinition.requireId(skillId);
        }
        @Override public String toString() {
            return "CHARACTER_HAS_SKILL:" + characterId + ":" + skillId;
        }
    }

    record LeaderCondition(String characterId) implements StoryStateCondition {
        public LeaderCondition {
            requireCharacter(characterId);
        }
    }

    record TaskStateCondition(String taskId, StoryJournal.TaskState expected) implements StoryStateCondition {
        public TaskStateCondition {
            EventDefinition.requireId(taskId);
            Objects.requireNonNull(expected);
        }
    }

    record TaskStageCondition(String taskId, int step) implements StoryStateCondition {
        public TaskStageCondition {
            EventDefinition.requireId(taskId);
            if (step < 1) {
                throw new IllegalArgumentException("Task stage must be positive");
            }
        }
    }

    record CharacterFacts(int level, int hp, boolean poisoned, Set<String> skillIds) {
        public CharacterFacts(int level, int hp, boolean poisoned) {
            this(level, hp, poisoned, null);
        }
        public CharacterFacts {
            skillIds = skillIds == null ? null : Set.copyOf(skillIds);
            if (level < 1 || hp < 0) {
                throw new IllegalArgumentException("Invalid character facts");
            }
        }
    }

    /** A null facts object means these resources were not supplied. Only active members are included. */
    record Facts(Map<String, CharacterFacts> characters, String leader, Map<String, StoryJournal.Task> tasks) {
        public Facts {
            characters = Map.copyOf(characters);
            tasks = Map.copyOf(tasks);
            if (leader != null && !characters.containsKey(leader)) {
                throw new IllegalArgumentException("Leader is not active");
            }
        }
    }

    private static void requireCharacter(String id) {
        new EventDefinition.PartyMemberCondition(id, true);
    }

    static StoryStateCondition parse(String value) {
        String[] words = value.split(":", -1);
        int expected = switch (words[0]) {
            case "CHARACTER_LEVEL_AT_LEAST", "CHARACTER_LEVEL_BELOW", "CHARACTER_STATUS", "CHARACTER_HAS_SKILL", "TASK_STATE", "TASK_STAGE" -> 3;
            case "CHARACTER_ALIVE", "CHARACTER_FALLEN", "LEADER_IS" -> 2;
            default -> throw new IllegalArgumentException("Unknown story state condition: " + value);
        };
        if (words.length != expected) {
            throw new IllegalArgumentException("Invalid story state condition: " + value);
        }
        return switch (words[0]) {
            case "CHARACTER_LEVEL_AT_LEAST" -> new CharacterCondition(words[1], Kind.LEVEL_AT_LEAST, Integer.parseInt(words[2]));
            case "CHARACTER_LEVEL_BELOW" -> new CharacterCondition(words[1], Kind.LEVEL_BELOW, Integer.parseInt(words[2]));
            case "CHARACTER_ALIVE" -> new CharacterCondition(words[1], Kind.ALIVE, 0);
            case "CHARACTER_FALLEN" -> new CharacterCondition(words[1], Kind.FALLEN, 0);
            case "CHARACTER_STATUS" -> {
                if (!"POISON".equals(words[2])) {
                    throw new IllegalArgumentException("Only persistent POISON is supported");
                }
                yield new CharacterCondition(words[1], Kind.POISON, 0);
            }
            case "CHARACTER_HAS_SKILL" -> new SkillCondition(words[1], words[2]);
            case "LEADER_IS" -> new LeaderCondition(words[1]);
            case "TASK_STATE" -> new TaskStateCondition(words[1], StoryJournal.TaskState.valueOf(words[2]));
            case "TASK_STAGE" -> new TaskStageCondition(words[1], Integer.parseInt(words[2]));
            default -> throw new IllegalArgumentException("Unknown story state condition: " + value);
        };
    }

    default void validateReferences(Set<String> characters, Map<String, StoryJournal.Task> tasks) {
        validateReferences(characters, tasks, Set.of());
    }

    default void validateReferences(Set<String> characters, Map<String, StoryJournal.Task> tasks, Set<String> skills) {
        switch (this) {
            case SkillCondition c -> {
                requireKnownCharacter(characters, c.characterId());
                if (!skills.contains(c.skillId())) {
                    throw new IllegalArgumentException("Unknown skill: " + c.skillId());
                }
            }
            case CharacterCondition c -> requireKnownCharacter(characters, c.characterId());
            case LeaderCondition c -> requireKnownCharacter(characters, c.characterId());
            case TaskStateCondition c -> {
                var task = requireKnownTask(tasks, c.taskId());
                if (c.expected() == StoryJournal.TaskState.FAILED && (task.plan() == null || task.plan().failure() == null)) {
                    throw new IllegalArgumentException("Task cannot fail: " + c.taskId());
                }
            }
            case TaskStageCondition c -> {
                var task = requireKnownTask(tasks, c.taskId());
                if (c.step() > task.stageCount()) {
                    throw new IllegalArgumentException("Unknown task stage: " + c.taskId() + ":" + c.step());
                }
            }
        }
    }

    private static void requireKnownCharacter(Set<String> characters, String id) {
        if (!characters.contains(id)) {
            throw new IllegalArgumentException("Unknown character: " + id);
        }
    }

    private static StoryJournal.Task requireKnownTask(Map<String, StoryJournal.Task> tasks, String id) {
        var task = tasks.get(id);
        if (task == null) {
            throw new IllegalArgumentException("Unknown task: " + id);
        }
        return task;
    }

    default Truth evaluate(Facts facts, Map<String, Boolean> flags) {
        if (facts == null) {
            return Truth.UNKNOWN;
        }
        return switch (this) {
            case CharacterCondition c -> {
                var state = facts.characters().get(c.characterId());
                if (state == null) {
                    yield Truth.UNKNOWN;
                }
                yield Truth.of(switch (c.kind()) {
                    case LEVEL_AT_LEAST -> state.level() >= c.threshold();
                    case LEVEL_BELOW -> state.level() < c.threshold();
                    case ALIVE -> state.hp() > 0;
                    case FALLEN -> state.hp() == 0;
                    case POISON -> state.poisoned();
                });
            }
            case SkillCondition c -> {
                var state = facts.characters().get(c.characterId());
                yield state == null || state.skillIds() == null ? Truth.UNKNOWN
                    : Truth.of(state.skillIds().contains(c.skillId()));
            }
            case LeaderCondition c -> facts.leader() == null ? Truth.UNKNOWN : Truth.of(facts.leader().equals(c.characterId()));
            case TaskStateCondition c -> {
                var task = facts.tasks().get(c.taskId());
                yield task == null ? Truth.UNKNOWN : Truth.of(task.view(flags).state() == c.expected());
            }
            case TaskStageCondition c -> {
                var task = facts.tasks().get(c.taskId());
                if (task == null) {
                    yield Truth.UNKNOWN;
                }
                yield Truth.of(task.activeStage(flags) == c.step());
            }
        };
    }
}
