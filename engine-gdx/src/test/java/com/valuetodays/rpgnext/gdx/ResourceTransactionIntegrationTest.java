package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Isolated external-content transaction route; no changes to shipped rules or maps. */
class ResourceTransactionIntegrationTest {
    @TempDir Path root;
    private static final String STUDY = "f19_study";
    private static final String MANUAL = "f19_manual";

    private StoryContentBundle fixture() throws Exception {
        Path source = root.resolve("external-transaction-fixture");
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        var reader = new com.badlogic.gdx.utils.JsonReader();
        Path skills = source.resolve(manifest.rules().get("skills"));
        var skillJson = reader.parse(Files.readString(skills));
        skillJson.get("skills").addChild(reader.parse("""
            {"id":"f19_study","name":"隔离试验剑法","mp":1,"effect":"DAMAGE","power":7}
            """));
        Files.writeString(skills, skillJson.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        Path items = source.resolve(manifest.rules().get("items"));
        var itemJson = reader.parse(Files.readString(items));
        itemJson.get("items").addChild(reader.parse("""
            {"id":"f19_manual","name":"隔离试验秘籍","type":"GOODS","quest":false}
            """));
        Files.writeString(items, itemJson.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));

        Path chapter = source.resolve(manifest.chapter());
        String raw = Files.readString(chapter);
        String tasks = raw.lines().filter(line -> line.startsWith("story.tasks=")).findFirst().orElseThrow();
        String changed = raw.replace(tasks, tasks + ",f19_trial")
            .replace("map.M01.events=", "map.M01.events=f19_ask,f19_supply,f19_teacher,f19_choice,");
        assertNotEquals(raw, changed);
        var text = new StringBuilder(changed).append('\n').append("""
            story.task.f19_trial.name=隔离试验委托
            story.task.f19_trial.main=false
            story.task.f19_trial.start=f19_requested
            story.task.f19_trial.steps=reward
            story.task.f19_trial.reward.done=f19_funded
            story.task.f19_trial.reward.objective=领取隔离试验奖励。
            """);
        append(text, "f19_ask", """
            triggers=ACTOR:zhou
            conditions=FLAG_FALSE:f19_requested
            repeat=ONCE
            priority=650
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=请领取隔离试验委托奖励。
            action.2.type=SET_FLAG
            action.2.flag=f19_requested
            action.2.value=true
            """);
        append(text, "f19_supply", """
            triggers=ACTOR:merchant
            conditions=FLAG_TRUE:f19_requested;FLAG_FALSE:f19_funded
            repeat=ONCE
            priority=650
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=这是隔离试验奖励。
            action.2.type=RESOURCE_TRANSACTION
            action.2.operation.1.type=GAIN_MONEY
            action.2.operation.1.amount=20
            action.2.operation.2.type=GAIN_ITEM
            action.2.operation.2.item=f19_manual
            action.2.operation.2.quantity=1
            action.2.operation.3.type=GAIN_ITEM
            action.2.operation.3.item=tonic
            action.2.operation.3.quantity=1
            action.2.expected=f19_requested:true;f19_funded:false
            action.2.updates=f19_funded:true
            """);
        append(text, "f19_teacher", """
            triggers=ACTOR:net_mender
            conditions=FLAG_FALSE:f19_learned
            repeat=ONCE
            priority=650
            lock=ALL
            actions=2
            action.1.type=CONFIRM
            action.1.prompt=支付十两与一本秘籍学习武学？
            action.2.type=RESOURCE_TRANSACTION
            action.2.operation.1.type=SPEND_MONEY
            action.2.operation.1.amount=10
            action.2.operation.2.type=TAKE_ITEM
            action.2.operation.2.item=f19_manual
            action.2.operation.2.quantity=1
            action.2.operation.3.type=GAIN_ITEM
            action.2.operation.3.item=herb
            action.2.operation.3.quantity=1
            action.2.operation.4.type=LEARN_SKILL
            action.2.operation.4.target=char_a
            action.2.operation.4.skill=f19_study
            action.2.expected=f19_learned:false
            action.2.updates=f19_learned:true
            """);
        append(text, "f19_choice", """
            triggers=ACTOR:zhou
            conditions=FLAG_TRUE:f19_requested
            repeat=REPEATABLE
            priority=649
            lock=ALL
            actions=1
            action.1.type=CHOICE
            action.1.prompt=展示武学？
            action.1.count=2
            action.1.default=trained
            action.1.option.1.id=trained
            action.1.option.1.label=已习得
            action.1.option.1.when=CHARACTER_HAS_SKILL:char_a:f19_study
            action.1.option.1.actions=1
            action.1.option.1.action.1.type=SET_FLAG
            action.1.option.1.action.1.flag=f19_exhibited
            action.1.option.1.action.1.value=true
            action.1.option.2.id=leave
            action.1.option.2.label=离开
            action.1.option.2.actions=1
            action.1.option.2.action.1.type=SAY
            action.1.option.2.action.1.speaker=测试
            action.1.option.2.action.1.text=下次再来。
            """);
        Files.writeString(chapter, text.toString());
        return StoryContentBundle.load(source);
    }

    private static void append(StringBuilder text, String id, String fields) {
        for (String line : fields.lines().toList()) {
            text.append("map.M01.event.").append(id).append('.').append(line).append('\n');
        }
    }

    private static TaskState task(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyTasks().stream().filter(t -> t.id().equals("f19_trial")).findFirst().orElseThrow().state();
    }

    @Test void rewardFundsRetryAndPaidLearningSurvivesBattleAndDiskRoundTrip() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(fixture());
        var initial = p.game.snapshot();
        assertEquals(0, initial.silver());
        assertEquals(0, initial.bag().count(MANUAL));
        assertEquals(TaskState.NOT_STARTED, task(p));
        p.talkActor("zhou", "f19_ask");
        assertEquals(TaskState.ACTIVE, task(p));
        p.approachActor("net_mender");
        var before = p.game.snapshot();
        p.game.drainResourceFeedback();
        p.talkActor("net_mender", "f19_teacher");
        assertEquals(EventScheduler.Outcome.FAILED, StoryDiagnosis.latestTransaction(p.game, "f19_teacher").outcome());
        assertEquals(before, p.game.snapshot());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "f19_teacher")));

        p.talkActor("merchant", "f19_supply");
        assertEquals(TaskState.COMPLETE, task(p));
        assertEquals(20, p.game.silver());
        assertEquals(initial.bag().add(MANUAL, 1).add("tonic", 1), p.game.bag());
        assertEquals(3, p.game.drainResourceFeedback().size());
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "f19_supply")));
        p.roundTrip(root.resolve("reward.sav"));

        p.approachActor("net_mender");
        before = p.game.snapshot();
        p.interactActor("net_mender");
        p.expectEvent("f19_teacher");
        assertNotNull(p.game.runtime().choicePrompt());
        p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(before, p.game.snapshot());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertNull(StoryDiagnosis.latestTransaction(p.game, "f19_teacher"));
        p.talkActor("net_mender", "f19_teacher");
        assertEquals(EventScheduler.Outcome.SUCCESS, StoryDiagnosis.latestTransaction(p.game, "f19_teacher").outcome());
        assertEquals(10, p.game.silver());
        assertEquals(before.bag().remove(MANUAL, 1).add("herb", 1), p.game.bag());
        assertEquals(3, p.game.drainResourceFeedback().size());
        assertTrue(p.game.heroState().hasSkill(STUDY));
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "f19_teacher")));
        p.roundTrip(root.resolve("learned.sav"));
        assertTrue(p.game.heroState().hasSkill(STUDY));
        var committedBag = p.game.bag();
        p.interactActor("net_mender");
        p.drain();
        assertEquals(10, p.game.silver());
        assertEquals(committedBag, p.game.bag());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertNull(StoryDiagnosis.latestTransaction(p.game, "f19_teacher"));
        p.interactActor("zhou");
        p.expectEvent("f19_choice");
        assertEquals("trained", p.game.runtime().dialogueChoiceView().selectedId());
        p.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        p.drain();
        assertTrue(p.game.runtime().progress().flag("f19_exhibited"));

        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.enter("east_exit");
        p.interactRegion("kite_tree");
        p.expectEvent("kite_tree");
        p.drain();
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        var battle = p.game.battle();
        assertTrue(battle.skillTargets("char_a", STUDY).contains("kite_robber"));
        int mp = battle.combatant("char_a").mp();
        var commands = new ArrayList<BattleEngine.Command>();
        for (String actor : battle.awaitingCommands()) {
            commands.add(actor.equals("char_a") ? BattleEngine.Command.skill(actor, "kite_robber", STUDY)
                : BattleEngine.Command.attack(actor, "kite_robber"));
        }
        p.game.resolveRound(commands);
        assertEquals(mp - 1, battle.combatant("char_a").mp());
        p.fight(true);
        p.drain();
        p.roundTrip(root.resolve("after-battle.sav"));
        assertTrue(p.game.heroState().hasSkill(STUDY));
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "f19_teacher")));
        p.game.newGame();
        assertFalse(p.game.heroState().hasSkill(STUDY));
        assertEquals(initial.silver(), p.game.silver());
        assertEquals(initial.bag(), p.game.bag());
        assertEquals(TaskState.NOT_STARTED, task(p));
        assertFalse(p.game.runtime().progress().flag("f19_learned"));
    }

    @Test void replayShowsUnavailableChoiceAndActualAtomicCommitOutcomes() throws Exception {
        StoryReplay.run("f19-composite-route", List.of(
            "talk zhou f19_ask", "drain", "task f19_trial ACTIVE",
            "talk zhou f19_choice", "choice trained HIDDEN", "choice leave SELECTED", "choose cancel", "drain",
            "talk net_mender f19_teacher", "drain", "transaction f19_teacher FAILED", "silver 0",
            "talk merchant f19_supply", "drain", "transaction f19_supply SUCCESS", "task f19_trial COMPLETE", "silver 20",
            "bag f19_manual 1", "talk net_mender f19_teacher", "drain", "transaction f19_teacher SUCCESS", "silver 10",
            "bag f19_manual 0", "state CHARACTER_HAS_SKILL:char_a:f19_study TRUE", "saveReload",
            "talk zhou f19_choice", "choice trained SELECTED", "choose trained", "drain", "flag f19_exhibited true",
            "task f19_trial COMPLETE", "silver 10"), root, fixture());
    }
}
