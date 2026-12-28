package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ConditionalChoiceIntegrationTest {
    @TempDir Path root;

    private static StoryContentBundle fixture(String hiddenWhen) throws Exception {
        String prefix = "map.M01.event.choice_practice.";
        String action = prefix + "action.1.";
        return WhenIntegrationTest.fixture(text -> text.replace("map.M01.events=", "map.M01.events=choice_practice,choice_counter,")
            .replace("story.tasks=", "story.tasks=choice_task,") + "\n" + StoryCompatibility.VISITS + """
            story.task.choice_task.name=隔离练习
            story.task.choice_task.main=false
            story.task.choice_task.start=choice_started
            story.task.choice_task.steps=finish
            story.task.choice_task.finish.done=choice_done
            story.task.choice_task.finish.objective=完成练习
            map.M01.event.choice_counter.triggers=ACTOR:zhou
            map.M01.event.choice_counter.conditions=
            map.M01.event.choice_counter.when=FLAG_TRUE:choice_started AND ifvar practice_visits == 0
            map.M01.event.choice_counter.actions=2
            map.M01.event.choice_counter.action.1.type=SAY
            map.M01.event.choice_counter.action.1.speaker=周师傅
            map.M01.event.choice_counter.action.1.text=记下练习次数。
            map.M01.event.choice_counter.action.2.type=ADD_VAR
            map.M01.event.choice_counter.action.2.id=practice_visits
            map.M01.event.choice_counter.action.2.value=1
            map.M01.event.choice_counter.repeat=ONCE
            map.M01.event.choice_counter.priority=600
            map.M01.event.choice_counter.lock=ALL
            """ + prefix + "triggers=ACTOR:zhou\n"
            + prefix + "conditions=\n" + prefix + "actions=1\n"
            + prefix + "repeat=REPEATABLE\n" + prefix + "priority=500\n" + prefix + "lock=ALL\n"
            + action + "type=CHOICE\n" + action + "prompt=进行练习吗？\n" + action + "count=4\n"
            + action + "default=finish\n"
            + option(action, 1, "finish", "完成", "choice_done")
            + action + "option.1.when=" + hiddenWhen + "\n"
            + option(action, 2, "companion", "同伴练习", "choice_companion")
            + action + "option.2.when=CHARACTER_ALIVE:char_b\n"
            + action + "option.2.unavailable=DISABLE\n" + action + "option.2.reason=需要同伴在队\n"
            + option(action, 3, "begin", "开始", "choice_started")
            + action + "option.4.id=leave\n" + action + "option.4.label=离开\n"
            + action + "option.4.actions=1\n" + action + "option.4.action.1.type=SAY\n"
            + action + "option.4.action.1.speaker=周师傅\n" + action + "option.4.action.1.text=下次再来。\n");
    }

    private static String option(String action, int i, String id, String label, String flag) {
        String p = action + "option." + i + ".";
        return p + "id=" + id + "\n" + p + "label=" + label + "\n" + p + "actions=1\n"
            + p + "action.1.type=SET_FLAG\n" + p + "action.1.flag=" + flag + "\n"
            + p + "action.1.value=true\n";
    }

    private static final String WHEN = "TASK_STATE:choice_task:ACTIVE AND ifvar practice_visits >= 1"
        + " AND PARTY_HAS:char_a AND (ifequip sword OR ifitem sword OR CHARACTER_ALIVE:char_a)";

    @Test void hiddenDisabledDefaultCancellationAndStableReplayAfterDiskRestore() throws Exception {
        var bundle = fixture(WHEN);
        StoryReplay.run("conditional-choice", List.of(
            "talk zhou choice_practice", "choice finish HIDDEN", "choice companion DISABLED",
            "choice begin SELECTED", "choice leave ENABLED", "choose cancel", "drain",
            "flag choice_started false", "var practice_visits 0",
            "talk zhou choice_practice", "choose begin", "drain", "flag choice_started true",
            "flag choice_done false", "flag choice_companion false", "var practice_visits 0",
            "talk zhou choice_counter", "drain", "var practice_visits 1",
            "saveReload", "talk zhou choice_practice", "choice finish SELECTED",
            "choice companion DISABLED", "choose finish", "drain",
            "task choice_task COMPLETE", "var practice_visits 1", "flag choice_companion false",
            "talk zhou choice_practice", "choice finish HIDDEN", "choose cancel", "drain",
            "var practice_visits 1"), root, bundle);
        var error = assertThrows(AssertionError.class, () -> StoryReplay.run("disabled", List.of(
            "talk zhou choice_practice", "choose companion"), root, bundle));
        assertTrue(error.getMessage().contains("Unknown or unavailable option"));
    }

    @Test void authorToolsSeparateBranchesFromAdmissionAndDoNotMutateSession() throws Exception {
        var bundle = fixture(WHEN);
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.approachActor("zhou");
        var before = p.game.snapshot();
        var lines = StoryDiagnosis.front(p.game, p.game.runtime().movement().position("zhou"));
        assertTrue(lines.stream().anyMatch(s -> s.contains("option finish FALSE HIDE")), lines.toString());
        assertTrue(lines.stream().anyMatch(s -> s.contains("option companion UNKNOWN DISABLE")), lines.toString());
        assertEquals(before, p.game.snapshot());
        var index = StoryIndex.from(bundle);
        var node = index.nodes().get("M01/choice_practice");
        assertEquals(2, node.conditionalBranches().size());
        assertTrue(node.needs().isEmpty());
        assertTrue(node.variableReads().isEmpty());
        assertTrue(node.actors().contains("char_b"));
        assertTrue(index.incoming(node.key()).stream().anyMatch(e -> e.via().contains("对白分支 1.finish 任务状态 choice_task")));
        assertTrue(index.incoming(node.key()).stream().anyMatch(e -> e.via().contains("对白分支 1.finish 整数变量 practice_visits")));
        assertFalse(StoryAudit.check(bundle, index).stream().anyMatch(f -> f.event().equals(node.key()) && f.code().equals("CYCLE")));
        var html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains("需要同伴在队"));
        assertTrue(html.contains("TASK_STATE:choice_task:ACTIVE"));
        assertTrue(html.contains("默认　finish"));
    }

    @Test void itemAndEquipmentOptionsRespondToRealInventoryAndDiskRestore() throws Exception {
        for (String predicate : List.of("ifitem sword", "ifequip sword")) {
            var p = new ChapterOnePlaythroughTest.Playthrough(fixture(predicate));
            boolean item = predicate.startsWith("ifitem");
            assertChoiceAndCancel(p, item ? "finish" : "begin");
            p.game.openInventory();
            p.game.equip("sword", "char_a");
            p.game.closeInventory();
            assertChoiceAndCancel(p, item ? "begin" : "finish");
            p.roundTrip(root.resolve(item ? "item-option.sav" : "equip-option.sav"));
            assertChoiceAndCancel(p, item ? "begin" : "finish");
        }
    }

    private static void assertChoiceAndCancel(ChapterOnePlaythroughTest.Playthrough p, String selected) {
        p.interactActor("zhou");
        p.expectEvent("choice_practice");
        var r = p.game.runtime();
        for (int i = 0; i < 100 && r.dialogueChoiceView() == null; i++) {
            p.update(.01, com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input.NONE);
        }
        var view = r.dialogueChoiceView();
        assertNotNull(view);
        assertEquals(selected, view.selectedId());
        assertEquals(selected.equals("finish"), view.enabledIds().contains("finish"));
        p.update(0, new com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        p.drain();
        assertFalse(p.game.runtime().progress().flag("choice_done"));
        assertFalse(p.game.runtime().progress().flag("choice_started"));
        assertTrue(p.game.canSave());
    }

    @Test void deadBranchReferencesStillRequireKnownTaskAndCharacter() {
        for (String atom : List.of("TASK_STATE:missing:ACTIVE", "CHARACTER_ALIVE:char_zzz", "ifvar missing == 0")) {
            assertThrows(IllegalArgumentException.class, () -> fixture("FLAG_FALSE:choice_started OR " + atom), atom);
        }
    }
}
