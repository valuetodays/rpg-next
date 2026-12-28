package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StoryStateIntegrationTest {
    @TempDir Path root;

    private static String event(String id, String when, String flag) {
        return """
            map.M01.event.%s.triggers=ACTOR:zhou
            map.M01.event.%s.conditions=
            map.M01.event.%s.when=%s
            map.M01.event.%s.actions=2
            map.M01.event.%s.action.1.type=SAY
            map.M01.event.%s.action.1.speaker=周师傅
            map.M01.event.%s.action.1.text=练习。
            map.M01.event.%s.action.2.type=SET_FLAG
            map.M01.event.%s.action.2.flag=%s
            map.M01.event.%s.action.2.value=true
            map.M01.event.%s.repeat=ONCE
            map.M01.event.%s.priority=500
            map.M01.event.%s.lock=ALL
            """.formatted(id,id,id,when,id,id,id,id,id,id,flag,id,id,id,id);
    }

    private static StoryContentBundle fixture(String extra) throws Exception {
        return WhenIntegrationTest.fixture(text -> text.replace("story.tasks=", "story.tasks=practice,")
            .replace("map.M01.events=", "map.M01.events=practice_start,practice_first,practice_second,") + """

            story.task.practice.name=练习
            story.task.practice.main=false
            story.task.practice.start=practice_started
            story.task.practice.steps=first,second
            story.task.practice.first.done=practice_first_done
            story.task.practice.first.objective=第一步
            story.task.practice.second.done=practice_second_done
            story.task.practice.second.objective=第二步
            """ + event("practice_start", "TASK_STATE:practice:NOT_STARTED AND CHARACTER_ALIVE:char_a"
                + " AND CHARACTER_LEVEL_AT_LEAST:char_a:1 AND LEADER_IS:char_a AND NOT CHARACTER_STATUS:char_a:POISON"
                + extra, "practice_started")
            + event("practice_first", "TASK_STAGE:practice:1", "practice_first_done")
            + event("practice_second", "TASK_STAGE:practice:2", "practice_second_done"));
    }

    @Test void taskBranchProgressAndReadOnlyStateSurviveDiskRestore() throws Exception {
        var bundle = fixture("");
        StoryReplay.run("state.story", List.of(
            "state CHARACTER_ALIVE:char_b UNKNOWN",
            "state LEADER_IS:char_a TRUE",
            "state TASK_STATE:practice:NOT_STARTED TRUE",
            "talk zhou practice_start", "drain",
            "state TASK_STAGE:practice:1 TRUE",
            "talk zhou practice_first", "drain",
            "state TASK_STAGE:practice:2 TRUE", "saveReload",
            "state TASK_STAGE:practice:2 TRUE",
            "talk zhou practice_second", "drain",
            "state TASK_STATE:practice:COMPLETE TRUE",
            "state TASK_STAGE:practice:2 FALSE",
            "talk zhou npc_zhou_default", "drain"), root, bundle);
        var index = StoryIndex.from(bundle);
        assertTrue(index.incoming("M01/practice_first").stream().anyMatch(link ->
            link.from().equals("M01/practice_start") && link.via().contains("任务状态 practice")));
    }

    @Test void debugReadsShareSnapshotAndRejectUnknownReferencesInDeadArms() throws Exception {
        var bundle = fixture("");
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.approachActor("zhou");
        var before = p.game.snapshot();
        var lines = StoryDiagnosis.front(p.game, p.game.runtime().movement().position("zhou"));
        assertTrue(lines.stream().anyMatch(line -> line.contains("when TRUE")), lines.toString());
        assertEquals(before, p.game.snapshot());
        for (String invalid : List.of("CHARACTER_ALIVE:char_zzz", "TASK_STAGE:practice:3", "TASK_STATE:missing:ACTIVE")) {
            var error = assertThrows(IllegalArgumentException.class, () -> fixture(" OR " + invalid));
            assertTrue(error.getMessage().contains("map.M01.event.practice_start.when column "), error.toString());
        }
    }
}
