package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.content.StoryJournal;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.ConditionExpression.Truth.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryStateConditionTest {
    private static final StoryJournal.Task TASK = new StoryJournal.Task("practice", "Practice", false,
        "started", List.of(new StoryJournal.Step("first", "First"), new StoryJournal.Step("second", "Second")));
    private static final StoryStateCondition.Facts FACTS = new StoryStateCondition.Facts(
        Map.of("char_a", new StoryStateCondition.CharacterFacts(3, 4, true),
            "char_b", new StoryStateCondition.CharacterFacts(1, 0, false)),
        "char_b", Map.of("practice", TASK));

    private static ConditionExpression.Truth read(String source, Map<String, Boolean> flags) {
        var condition = StoryStateCondition.parse(source);
        var resources = new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b"), Set.of(), Map.of(), FACTS);
        return EventMatcher.evaluate(condition, null, null, flags, resources);
    }

    @Test void characterStateAndLeaderUseActualValues() {
        assertEquals(TRUE, read("CHARACTER_LEVEL_AT_LEAST:char_a:3", Map.of()));
        assertEquals(FALSE, read("CHARACTER_LEVEL_BELOW:char_a:3", Map.of()));
        assertEquals(TRUE, read("CHARACTER_LEVEL_BELOW:char_b:2", Map.of()));
        assertEquals(TRUE, read("CHARACTER_ALIVE:char_a", Map.of()));
        assertEquals(FALSE, read("CHARACTER_ALIVE:char_b", Map.of()));
        assertEquals(TRUE, read("CHARACTER_FALLEN:char_b", Map.of()));
        assertEquals(TRUE, read("CHARACTER_STATUS:char_a:POISON", Map.of()));
        assertEquals(FALSE, read("CHARACTER_STATUS:char_b:POISON", Map.of()));
        assertEquals(TRUE, read("LEADER_IS:char_b", Map.of()));
        assertEquals(FALSE, read("LEADER_IS:char_a", Map.of()));
    }

    @Test void missingContextCannotBeNegatedIntoEligibility() {
        var c = StoryStateCondition.parse("CHARACTER_ALIVE:char_c");
        assertEquals(UNKNOWN, read("CHARACTER_ALIVE:char_c", Map.of()));
        var not = new ConditionExpression.Not(new ConditionExpression.Atom(c, 1));
        var legacy = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"), Set.of());
        assertEquals(UNKNOWN, not.evaluate(a -> EventMatcher.evaluate(a, null, null, Map.of(), legacy)));
    }

    @Test void taskLifecycleAndStageUseJournalFlags() {
        var started = Map.of("started", true);
        var first = Map.of("started", true, "first", true);
        var complete = Map.of("started", true, "first", true, "second", true);
        assertEquals(TRUE, read("TASK_STATE:practice:NOT_STARTED", Map.of()));
        assertEquals(FALSE, read("TASK_STAGE:practice:1", Map.of()));
        assertEquals(TRUE, read("TASK_STATE:practice:ACTIVE", started));
        assertEquals(TRUE, read("TASK_STAGE:practice:1", started));
        assertEquals(TRUE, read("TASK_STAGE:practice:2", first));
        assertEquals(FALSE, read("TASK_STAGE:practice:1", first));
        assertEquals(TRUE, read("TASK_STATE:practice:COMPLETE", complete));
        assertEquals(FALSE, read("TASK_STAGE:practice:2", complete));
        assertEquals(UNKNOWN, read("TASK_STATE:missing:ACTIVE", Map.of()));
    }

    @Test void rejectsInvalidSyntaxAndReferences() {
        for (String bad : List.of("CHARACTER_LEVEL_AT_LEAST:char_a:0", "CHARACTER_ALIVE:char_a:extra",
                "CHARACTER_STATUS:char_a:SLEEP", "LEADER_IS:bad", "TASK_STAGE:practice:0",
                "TASK_STATE:practice:OTHER", "TASK_STAGE:practice")) {
            assertThrows(IllegalArgumentException.class, () -> StoryStateCondition.parse(bad), bad);
        }
        var known = Set.of("char_a", "char_b");
        var tasks = Map.of("practice", TASK);
        StoryStateCondition.parse("TASK_STAGE:practice:2").validateReferences(known, tasks);
        for (String bad : List.of("LEADER_IS:char_c", "CHARACTER_ALIVE:char_c",
                "TASK_STATE:unknown:ACTIVE", "TASK_STAGE:practice:3")) {
            assertThrows(IllegalArgumentException.class, () -> StoryStateCondition.parse(bad).validateReferences(known, tasks), bad);
        }
    }
}
