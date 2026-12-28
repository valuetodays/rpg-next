package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.content.GameSession;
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

/** F18 isolated external rules and genuine chapter input; never changes bundled content. */
class SkillLearningIntegrationTest {
    @TempDir Path root;

    private static final String STUDY = "trial_study";
    private static final String HAS = "CHARACTER_HAS_SKILL:char_a:" + STUDY;

    private StoryContentBundle fixture() throws Exception {
        Path source = root.resolve("external-skill-fixture");
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path skills = source.resolve(manifest.rules().get("skills"));
        var json = new com.badlogic.gdx.utils.JsonReader().parse(Files.readString(skills));
        json.get("skills").addChild(new com.badlogic.gdx.utils.JsonReader().parse("""
            {"id":"trial_study","name":"隔离测试剑法","mp":1,"effect":"DAMAGE","power":7}
            """));
        Files.writeString(skills, json.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        Path chapter = source.resolve(manifest.chapter());
        String raw = Files.readString(chapter);
        String changed = raw.replace("map.M01.events=", "map.M01.events=f18_teacher,f18_duplicate,f18_choice,f18_wind,f18_train,f18_companion_teacher,f18_leave,f18_rejoin,");
        assertNotEquals(raw, changed);
        var text = new StringBuilder(changed).append('\n');
        append(text, "f18_teacher", """
            triggers=ACTOR:net_mender
            conditions=FLAG_FALSE:f18_learned
            repeat=ONCE
            priority=600
            lock=ALL
            actions=2
            action.1.type=CONFIRM
            action.1.prompt=习得测试剑法？
            action.2.type=LEARN_SKILL
            action.2.target=char_a
            action.2.skill=trial_study
            action.2.expected=f18_learned:false
            action.2.updates=f18_learned:true
            """);
        append(text, "f18_duplicate", """
            triggers=ACTOR:net_mender
            conditions=FLAG_TRUE:f18_learned
            repeat=ONCE
            priority=599
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=进行隔离测试。
            action.2.type=LEARN_SKILL
            action.2.target=char_a
            action.2.skill=trial_study
            action.2.expected=f18_duplicate_done:false
            action.2.updates=f18_duplicate_done:true
            """);
        append(text, "f18_wind", """
            triggers=ACTOR:merchant
            conditions=FLAG_TRUE:f18_learned;FLAG_FALSE:f18_wind_learned
            repeat=ONCE
            priority=600
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=进行隔离测试。
            action.2.type=LEARN_SKILL
            action.2.target=char_a
            action.2.skill=wind
            action.2.expected=f18_wind_learned:false
            action.2.updates=f18_wind_learned:true
            """);
        append(text, "f18_train", """
            triggers=ACTOR:merchant
            conditions=FLAG_TRUE:f18_wind_learned;FLAG_FALSE:f18_trained
            repeat=ONCE
            priority=599
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=进行隔离测试。
            action.2.type=GAIN_EXP
            action.2.target=char_a
            action.2.amount=20
            action.2.expected=f18_trained:false
            action.2.updates=f18_trained:true
            """);
        append(text, "f18_choice", """
            triggers=ACTOR:zhou
            conditions=
            repeat=REPEATABLE
            priority=500
            lock=ALL
            actions=1
            action.1.type=CHOICE
            action.1.prompt=试演武学？
            action.1.count=3
            action.1.default=trained
            action.1.option.1.id=trained
            action.1.option.1.label=已习得
            action.1.option.1.when=CHARACTER_HAS_SKILL:char_a:trial_study
            action.1.option.1.actions=1
            action.1.option.1.action.1.type=SET_FLAG
            action.1.option.1.action.1.flag=f18_exhibited
            action.1.option.1.action.1.value=true
            action.1.option.2.id=companion
            action.1.option.2.label=同伴演示
            action.1.option.2.when=CHARACTER_HAS_SKILL:char_b:trial_study
            action.1.option.2.unavailable=DISABLE
            action.1.option.2.reason=同伴尚未习得
            action.1.option.2.actions=1
            action.1.option.2.action.1.type=SAY
            action.1.option.2.action.1.speaker=测试
            action.1.option.2.action.1.text=同伴演示。
            action.1.option.3.id=leave
            action.1.option.3.label=离开
            action.1.option.3.actions=1
            action.1.option.3.action.1.type=SAY
            action.1.option.3.action.1.speaker=测试
            action.1.option.3.action.1.text=下次再来。
            """);
        append(text, "f18_companion_teacher", """
            triggers=ACTOR:zhou
            conditions=FLAG_TRUE:healer_joined;FLAG_FALSE:f18_companion_learned
            repeat=ONCE
            priority=700
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=同伴习得测试剑法。
            action.2.type=LEARN_SKILL
            action.2.target=char_b
            action.2.skill=trial_study
            action.2.expected=f18_companion_learned:false
            action.2.updates=f18_companion_learned:true
            """);
        append(text, "f18_leave", """
            triggers=ACTOR:net_mender
            conditions=FLAG_TRUE:f18_companion_learned;FLAG_TRUE:healer_joined;FLAG_FALSE:f18_left
            repeat=ONCE
            priority=700
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=同伴暂时离队。
            action.2.type=COMMIT_FLAGS
            action.2.expected=healer_joined:true;f18_left:false
            action.2.updates=healer_joined:false;f18_left:true
            """);
        append(text, "f18_rejoin", """
            triggers=ACTOR:net_mender
            conditions=FLAG_TRUE:f18_left;FLAG_FALSE:healer_joined
            repeat=ONCE
            priority=701
            lock=ALL
            actions=2
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=同伴再次入队。
            action.2.type=COMMIT_FLAGS
            action.2.expected=healer_joined:false
            action.2.updates=healer_joined:true
            """);
        Files.writeString(chapter, text.toString());
        return StoryContentBundle.load(source);
    }

    private static void append(StringBuilder text, String id, String fields) {
        for (String line : fields.lines().toList()) {
            text.append("map.M01.event.").append(id).append('.').append(line).append('\n');
        }
    }

    @Test void isolatedChoicesReplayAndAuthorToolsFollowActualLearning() throws Exception {
        var bundle = fixture();
        assertFalse(bundle.base().battle().heroGrowth().skills(0).stream().anyMatch(s -> s.id().equals(STUDY)));
        StoryReplay.run("f18-learning", List.of(
            "state " + HAS + " FALSE",
            "state CHARACTER_HAS_SKILL:char_b:trial_study UNKNOWN",
            "talk zhou f18_choice", "choice trained HIDDEN", "choice companion DISABLED",
            "choice leave SELECTED", "choose cancel", "drain", "flag f18_exhibited false",
            "talk net_mender f18_teacher", "drain", "flag f18_learned true",
            "state " + HAS + " TRUE", "saveReload", "state " + HAS + " TRUE",
            "talk zhou f18_choice", "choice trained SELECTED", "choice companion DISABLED",
            "choose trained", "drain", "flag f18_exhibited true",
            "talk net_mender f18_duplicate", "drain", "flag f18_duplicate_done false",
            "state " + HAS + " TRUE"), root, bundle);
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        assertPreview(p, "option trained FALSE HIDE", "facts=[slash]");
        p.talkActor("net_mender", "f18_teacher");
        assertPreview(p, "option trained TRUE ENABLED", "facts=[slash, trial_study]");
        var index = StoryIndex.from(bundle);
        var node = index.nodes().get("M01/f18_choice");
        assertTrue(index.incoming(node.key()).stream().anyMatch(e -> e.from().equals("M01/f18_teacher")
            && e.via().contains("对白分支 1.trained 武学可能来源 " + HAS)));
        assertFalse(StoryAudit.check(bundle, index).stream().anyMatch(f -> f.event().equals(node.key()) && f.code().equals("CYCLE")));
        var html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains(HAS));
        assertTrue(html.contains("同伴尚未习得"));
    }

    private static void assertPreview(ChapterOnePlaythroughTest.Playthrough p, String option, String facts) {
        p.approachActor("zhou");
        var before = p.game.snapshot();
        var rows = StoryDiagnosis.front(p.game, p.game.runtime().movement().position("zhou"));
        assertTrue(rows.stream().anyMatch(s -> s.contains(option)), rows.toString());
        assertTrue(rows.stream().anyMatch(s -> s.contains(HAS) && s.contains(facts)), rows.toString());
        assertTrue(rows.stream().anyMatch(s -> s.contains("option companion UNKNOWN DISABLE")), rows.toString());
        assertEquals(before, p.game.snapshot());
    }

    @Test void learnedSkillsFightAndPersistAcrossGrowthAndRealDiskRestore() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(fixture());
        p.approachActor("net_mender");
        var before = p.game.snapshot();
        p.interactActor("net_mender");
        p.expectEvent("f18_teacher");
        assertNotNull(p.game.runtime().choicePrompt());
        p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertTrue(p.game.canSave());
        assertEquals(before, p.game.snapshot());
        p.talkActor("net_mender", "f18_teacher");
        p.talkActor("net_mender", "f18_duplicate");
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "f18_duplicate")));
        assertTrue(p.game.runtime().history().stream().anyMatch(t -> "LEARN_SKILL".equals(t.actionType())
            && t.outcome() == EventScheduler.Outcome.FAILED));
        p.talkActor("merchant", "f18_wind");
        assertEquals(1, p.game.heroState().level());
        assertEquals(List.of(STUDY, "wind"), p.game.heroState().learnedSkills().stream().map(SkillDefinition::id).toList());
        p.roundTrip(root.resolve("before-battle.sav"));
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
        assertTrue(p.game.heroState().hasSkill(STUDY));
        assertEquals(List.of(STUDY, "wind"), p.game.heroState().learnedSkills().stream().map(SkillDefinition::id).toList());
        p.roundTrip(root.resolve("after-battle.sav"));
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("merchant", "f18_train");
        assertEquals(2, p.game.heroState().level());
        assertEquals(List.of("slash", "wind", STUDY), p.game.heroState().skills().stream().map(SkillDefinition::id).toList());
        assertEquals(List.of(STUDY, "wind"), p.game.heroState().learnedSkills().stream().map(SkillDefinition::id).toList());
        p.roundTrip(root.resolve("after-growth.sav"));
        p.game.newGame();
        assertEquals(List.of("slash"), p.game.heroState().skills().stream().map(SkillDefinition::id).toList());
        assertTrue(p.game.heroState().learnedSkills().isEmpty());
    }

    @Test void companionLearningRemainsStoredWhileUnavailableAndReturnsOnRejoin() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(fixture());
        var condition = com.valuetodays.rpgnext.core.event.StoryStateCondition.parse("CHARACTER_HAS_SKILL:char_b:" + STUDY);
        assertEquals("UNKNOWN", truth(p, condition));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertEquals("FALSE", truth(p, condition));
        p.talkActor("zhou", "f18_companion_teacher");
        assertEquals("TRUE", truth(p, condition));
        assertCompanionChoice(p, true);
        var learned = p.game.characters().get("char_b");
        assertEquals(List.of(STUDY), learned.learnedSkills().stream().map(SkillDefinition::id).toList());
        p.talkActor("net_mender", "f18_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        assertEquals(learned, p.game.characters().get("char_b"));
        assertEquals("UNKNOWN", truth(p, condition));
        assertCompanionChoice(p, false);
        p.roundTrip(root.resolve("departed-learned.sav"));
        assertEquals(learned, p.game.characters().get("char_b"));
        assertEquals("UNKNOWN", truth(p, condition));
        p.talkActor("net_mender", "f18_rejoin");
        assertTrue(p.game.isActiveIdentity("char_b"));
        assertEquals(learned, p.game.characters().get("char_b"));
        assertEquals("TRUE", truth(p, condition));
        p.roundTrip(root.resolve("rejoined-learned.sav"));
        assertEquals("TRUE", truth(p, condition));
        assertCompanionChoice(p, true);
        p.game.newGame();
        assertFalse(p.game.characters().containsKey("char_b"));
        assertEquals("UNKNOWN", truth(p, condition));
    }

    private static void assertCompanionChoice(ChapterOnePlaythroughTest.Playthrough p, boolean enabled) {
        p.interactActor("zhou");
        p.expectEvent("f18_choice");
        var r = p.game.runtime();
        for (int i = 0; i < 100 && r.dialogueChoiceView() == null; i++) {
            p.update(.01, RuntimeCoordinator.Input.NONE);
        }
        var view = r.dialogueChoiceView();
        assertNotNull(view);
        assertEquals(enabled, view.enabledIds().contains("companion"));
        assertEquals(enabled ? "companion" : "leave", view.selectedId());
        p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        p.drain();
        assertTrue(p.game.canSave());
    }

    private static String truth(ChapterOnePlaythroughTest.Playthrough p,
                                com.valuetodays.rpgnext.core.event.StoryStateCondition condition) {
        var before = p.game.snapshot();
        var r = p.game.conditionResources();
        var actual = condition.evaluate(r.storyFacts(), p.game.runtime().progress().flags());
        assertEquals(before, p.game.snapshot());
        return actual.name();
    }

    @Test void transactionAuthorToolsAndReplayUseActualAtomicOutcomes() throws Exception {
        var original = fixture();
        Path source = root.resolve("external-skill-fixture");
        Path chapter = source.resolve(original.manifest().chapter());
        String raw = Files.readString(chapter);
        String prefix = "map.M01.event.";
        String teacher = prefix + "f18_teacher.action.2.";
        String duplicate = prefix + "f18_duplicate.action.2.";
        String changed = raw.replace(teacher + "type=LEARN_SKILL\n" + teacher + "target=char_a\n"
                + teacher + "skill=trial_study",
            teacher + "type=RESOURCE_TRANSACTION\n" + teacher + "operation.1.type=GAIN_MONEY\n"
                + teacher + "operation.1.amount=7\n" + teacher + "operation.2.type=GAIN_ITEM\n"
                + teacher + "operation.2.item=herb\n" + teacher + "operation.2.quantity=1\n"
                + teacher + "operation.3.type=LEARN_SKILL\n" + teacher + "operation.3.target=char_a\n"
                + teacher + "operation.3.skill=trial_study")
            .replace(duplicate + "type=LEARN_SKILL\n" + duplicate + "target=char_a\n"
                + duplicate + "skill=trial_study",
            duplicate + "type=RESOURCE_TRANSACTION\n" + duplicate + "operation.1.type=SPEND_MONEY\n"
                + duplicate + "operation.1.amount=1\n" + duplicate + "operation.2.type=LEARN_SKILL\n"
                + duplicate + "operation.2.target=char_a\n" + duplicate + "operation.2.skill=trial_study");
        assertTrue(changed.contains(teacher + "type=RESOURCE_TRANSACTION"));
        assertTrue(changed.contains(duplicate + "type=RESOURCE_TRANSACTION"));
        Files.writeString(chapter, changed);
        var bundle = StoryContentBundle.load(source);
        var index = StoryIndex.from(bundle);
        var node = index.nodes().get("M01/f18_teacher");
        assertEquals(2, node.steps().size());
        assertEquals(3, node.resourceOperands().size());
        assertTrue(index.incoming("M01/f18_choice").stream().anyMatch(e -> e.from().equals(node.key())
            && e.via().contains("武学可能来源 " + HAS)));
        assertTrue(index.incoming("M01/f18_duplicate").stream().anyMatch(e -> e.from().equals(node.key())
            && e.via().startsWith("资源可能来源 silver")));
        assertFalse(StoryAudit.check(bundle, index).stream().anyMatch(f -> f.event().equals(node.key()) && f.code().equals("CYCLE")));
        String html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains("RESOURCE_TRANSACTION"));
        assertTrue(html.contains("2.operation.3"));
        assertTrue(html.contains("LEARN_SKILL char_a trial_study"));

        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.approachActor("net_mender");
        var before = p.game.snapshot();
        long silver = before.silver();
        int herbs = before.bag().count("herb");
        var rows = StoryDiagnosis.front(p.game, p.game.runtime().movement().position("net_mender"));
        assertTrue(rows.stream().anyMatch(r -> r.contains("RESOURCE_TRANSACTION 2 SNAPSHOT_ONLY")), rows.toString());
        assertTrue(rows.stream().anyMatch(r -> r.contains("GAIN_MONEY 7 silver=" + silver)), rows.toString());
        assertTrue(rows.stream().anyMatch(r -> r.contains("LEARN_SKILL char_a trial_study active=true learned=FALSE")), rows.toString());
        assertEquals(before, p.game.snapshot());
        assertNull(StoryDiagnosis.latestTransaction(p.game, "f18_teacher"));
        p.interactActor("net_mender");
        p.expectEvent("f18_teacher");
        assertNotNull(p.game.runtime().choicePrompt());
        p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertTrue(p.game.canSave());
        assertEquals(before, p.game.snapshot());
        assertNull(StoryDiagnosis.latestTransaction(p.game, "f18_teacher"), "Cancel never reaches the transaction");
        p.talkActor("net_mender", "f18_teacher");
        assertEquals(EventScheduler.Outcome.SUCCESS, StoryDiagnosis.latestTransaction(p.game, "f18_teacher").outcome());
        assertEquals(silver + 7, p.game.silver());
        assertEquals(herbs + 1, p.game.bag().count("herb"));
        p.talkActor("net_mender", "f18_duplicate");
        assertEquals(EventScheduler.Outcome.FAILED, StoryDiagnosis.latestTransaction(p.game, "f18_duplicate").outcome());
        assertEquals(silver + 7, p.game.silver());
        assertFalse(p.game.runtime().progress().flag("f18_duplicate_done"));

        StoryReplay.run("f19-transaction-tools", List.of(
            "talk net_mender f18_teacher", "drain", "transaction f18_teacher SUCCESS",
            "silver " + (silver + 7), "bag herb " + (herbs + 1), "state " + HAS + " TRUE",
            "talk net_mender f18_duplicate", "drain", "transaction f18_duplicate FAILED",
            "silver " + (silver + 7), "flag f18_duplicate_done false"), root, bundle);
    }
}
