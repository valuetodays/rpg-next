package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;

import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryVerificationTest {
    @TempDir Path root;

    @Test void removalChangesOnlyThreeDefinitionsAndLeavesOneDReference() throws Exception {
        var source = StoryDiff.Pack.open(null);
        var path = root.resolve("trial");
        StoryCleanup.candidate(path);
        var trial = StoryDiff.Pack.open(path);
        assertEquals(List.of(), StoryDiff.compare(source, source));
        var rows = StoryDiff.compare(source, trial);
        var expected = new TreeSet<>(List.of("FILE content-pack.properties",
            "FILE " + source.bundle().manifest().chapter()));
        StoryCleanup.REMOVED.forEach(key -> expected.add("EVENT- " + key));
        assertEquals(expected, new TreeSet<>(rows));
        assertEquals(Set.of("M03/npc_liuqinghe_treated#1"),
            StoryBindings.newlyBroken(StoryIndex.from(source.bundle()), StoryIndex.from(trial.bundle())));
        assertEquals(3, StoryDiff.compare(trial, source).stream().filter(r -> r.startsWith("EVENT+")).count());
        StoryDiff.main(new String[0]);
        System.out.println("F13_DIFF removed=3 orphan=1 persistedChanges=0");
    }

    @Test void stableIdsExposeOrderConditionsActionsAndLostPersistence() {
        var one = new EventDefinition("one", List.of(new ActorInteraction("host")), List.of(),
            List.of(new SetFlag("started", true)), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        var two = new EventDefinition("two", one.triggers(), List.of(), List.of(new Say("甲", "好")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
        var changed = new EventDefinition("one", one.triggers(), List.of(new FlagCondition("started", true)),
            List.of(new Say("甲", "已完成")), Eligibility.PLAYER, Repeat.REPEATABLE, 1, LockScope.ALL);
        var rows = StoryDiff.events(index(one, two), index(two, changed));
        assertTrue(rows.contains("PERSIST- ONCE M01/one"));
        assertTrue(rows.contains("PERSIST- FLAG started"));
        for (String prefix : List.of("ORDER ", "CONDITIONS ", "WRITES ", "SAY ", "DISPATCH ")) {
            assertTrue(rows.stream().anyMatch(s -> s.startsWith(prefix + "M01/one")), rows.toString());
        }
    }

    private static StoryIndex index(EventDefinition... entries) {
        var nodes = new LinkedHashMap<String, StoryIndex.Node>();
        for (var event : entries) {
            var node = StoryIndex.describe("M01", event);
            nodes.put(node.key(), node);
        }
        return new StoryIndex(nodes, List.of());
    }

    @Test void sameActorTextDriftIsVisibleAndDanglingCueFailsLoading() throws Exception {
        var before = IntegratedPlaytestTest.assembled(root);
        var pack = root.resolve("new");
        var file = pack.resolve(before.manifest().chapter());
        String original = Files.readString(file);
        String key = "map.M03.event.patient_scene.action.15.text=";
        assertTrue(original.contains(key));
        Files.writeString(file, original.replace(key, key + "复查"));
        var after = StoryDiff.Pack.open(pack);
        Files.writeString(file, original);
        var baseline = StoryDiff.Pack.open(pack);
        assertTrue(StoryBindings.compare(baseline, after, StoryIndex.from(before), StoryIndex.from(after.bundle()))
            .contains("REVIEW_TEXT M03/patient_scene#15"));
        Files.writeString(file, original + "\nmap.M03.event.missing.action.1.portraitActor=char_b\n");
        var error = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
        assertTrue(error.getMessage().contains("missing"));
    }

    @Test void formalSavesInBothDirectionsAndBothSelfReads() throws Exception {
        StoryCompatibility.formal(root);
    }

    @Test void originalDAndBothIntegratedDirections() throws Exception {
        StoryCompatibility.integrated(root);
    }

    @Test void replayChecksCharacterResourcesAcrossReload() throws Exception {
        var checks = List.of("vitals char_a 1 48 12", "knows char_a slash true",
            "knows char_a wind false", "poisoned char_a false");
        var lines = new ArrayList<>(checks);
        lines.add("saveReload");
        lines.addAll(checks);
        StoryReplay.run("resources.story", lines, root);
    }

    @Test void replayChecksRecruitedMemberAfterBattleAndReload() throws Exception {
        var lines = new ArrayList<>(StoryReplay.sample());
        int save = lines.lastIndexOf("saveReload");
        assertTrue(save > lines.indexOf("battle kite_robbery"));
        var checks = List.of("knows char_b heal true", "poisoned char_b false", "knows char_a slash true");
        lines.addAll(save, checks);
        lines.addAll(checks);
        StoryReplay.run("recruit.story", lines, root);
    }

    @Test void replayRejectsMissingMembersAndUnknownSkillsEvenForNegativeAssertions() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        for (var line : List.of("poisoned nonexistent false", "knows char_b heal false",
                "knows char_a unknown_skill false", "knows char_a slash yes", "vitals char_a 1 48")) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("bad.story", List.of("# probe", line), root, bundle));
            assertTrue(error.getMessage().contains("bad.story:2 [M01] " + line));
        }
    }

    @Test void replayIdentifiesWhichCharacterValueDiffers() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var cases = Map.of("vitals char_a 2 48 12", "Level", "vitals char_a 1 47 12", "HP",
            "vitals char_a 1 48 11", "MP", "knows char_a slash false", "Known skill",
            "poisoned char_a true", "Poison");
        for (var entry : cases.entrySet()) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("wrong.story", List.of(entry.getKey()), root, bundle));
            assertTrue(error.getMessage().contains(entry.getValue()), error::getMessage);
        }
    }

    private static List<String> throughKite() throws Exception {
        var lines = StoryReplay.sample();
        int index = lines.indexOf("battle kite_robbery");
        assertTrue(index >= 0);
        return new ArrayList<>(lines.subList(0, index + 1));
    }

    @Test void separatesKiteBattleFromRewardsAndStoryContinuation() throws Exception {
        var lines = throughKite();
        lines.addAll(List.of("battleDelta FIGHT mp/char_a -3", "battleDelta FIGHT mp/char_b 0",
            "battleDelta FIGHT bag/herb 0", "battleDelta REWARD silver 0", "battleDelta REWARD xp/char_a 0",
            "drain", "battleDelta STORY mp/char_a 0", "battleDelta STORY silver 0", "saveReload"));
        StoryReplay.run("kite-delta.story", lines, root);
    }

    @Test void checksActualDropsExperienceAndLevelOnlyAtSettlement() throws Exception {
        var pack = root.resolve("isolated");
        StoryContentBundle.exportBundled(pack);
        Path encounters;
        try (var files = Files.walk(pack)) {
            encounters = files.filter(p -> p.endsWith("encounters.json")).findFirst().orElseThrow();
        }
        String original = Files.readString(encounters);
        int start = original.indexOf("\"kite_robbery\"");
        assertTrue(start > 0);
        String changed = original.substring(start).replaceFirst("\"experience\": 0", "\"experience\": 20")
            .replaceFirst("\"silver\": 0", "\"silver\": 7")
            .replaceFirst("\"drops\": \\{\\}", "\"drops\": {\"herb\": 2}");
        Files.writeString(encounters, original.substring(0, start) + changed);
        var lines = throughKite();
        lines.addAll(List.of("battleDelta FIGHT xp/char_a 0", "battleDelta FIGHT silver 0",
            "battleDelta FIGHT bag/herb 0", "battleDelta REWARD xp/char_a 20",
            "battleDelta REWARD level/char_a 1", "battleDelta REWARD mp/char_a 0",
            "battleDelta REWARD bag/herb 2", "battleDelta REWARD silver 7",
            "drain", "battleDelta STORY xp/char_a 0", "battleDelta STORY bag/herb 0", "saveReload"));
        StoryReplay.run("drops.story", lines, root, StoryContentBundle.load(pack));
    }

    @Test void rejectsStaleBattleDeltasAfterReloadOrBeforeBattle() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var lines = throughKite();
        String delta = "battleDelta FIGHT silver 0";
        lines.addAll(List.of("drain", "saveReload", delta));
        for (var script : List.of(List.of(delta), lines)) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("expired.story", script, root, bundle));
            assertTrue(error.getMessage().contains("Expected adjacent battle"), error::getMessage);
        }
    }

    @Test void rejectsWrongResourcePhaseTimingAndDelta() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var cases = Map.of("FIGHT hp/char_d 0", "nonparticipant", "FIGHT bag/unknown 0", "Unknown resource",
            "STORY silver 0", "requires drain", "OTHER silver 0", "Unknown battle phase",
            "REWARD silver 1", "REWARD silver");
        for (var entry : cases.entrySet()) {
            var lines = throughKite();
            lines.add("battleDelta " + entry.getKey());
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("delta.story", lines, root, bundle));
            assertTrue(error.getMessage().contains("delta.story:" + lines.size()), error::getMessage);
            assertTrue(error.getMessage().contains(entry.getValue()), error::getMessage);
        }
    }

    @Test void defeatedKitePartyRestoresDiskSaveThenWinsAndReloads() throws Exception {
        var lines = throughKite();
        int approach = lines.indexOf("region kite_tree kite_tree");
        assertTrue(approach > 0);
        var retry = List.copyOf(lines.subList(approach, lines.size()));
        lines.subList(approach, lines.size()).clear();
        lines.add("retrySave");
        lines.addAll(retry.subList(0, retry.size() - 1));
        lines.addAll(List.of("defeat kite_robbery", "mode TITLE", "retryLoad", "mode EXPLORING",
            "map M04", "flag paper_kite_taken false", "vitals char_a 1 48 12"));
        lines.addAll(retry);
        lines.addAll(List.of("battleDelta FIGHT mp/char_a -3", "drain", "flag paper_kite_taken true",
            "saveReload", "flag paper_kite_taken true"));
        StoryReplay.run("retry.story", lines, root);
    }

    @Test void rejectsDisabledEscapeAndWrongEncounter() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        for (var command : List.of("escape kite_robbery", "defeat ambush")) {
            var lines = throughKite();
            lines.set(lines.size() - 1, command);
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("invalid.story", lines, root, bundle));
            assertTrue(error.getMessage().contains(command), error::getMessage);
            assertTrue(error.getMessage().contains(command.startsWith("escape") ? "Escape disabled" : "kite_robbery"),
                error::getMessage);
        }
    }

    @Test void titleRecoveryRequiresCurrentRunSaveAndRealDefeat() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        StoryReplay.run("previous.story", List.of("retrySave"), root, bundle);
        var lines = throughKite();
        lines.set(lines.size() - 1, "defeat kite_robbery");
        lines.add("retryLoad");
        var missing = assertThrows(AssertionError.class,
            () -> StoryReplay.run("missing.story", lines, root, bundle));
        assertTrue(missing.getMessage().contains("[TITLE] retryLoad"), missing::getMessage);
        assertTrue(missing.getMessage().contains("Missing retrySave"), missing::getMessage);
        var early = assertThrows(AssertionError.class,
            () -> StoryReplay.run("early.story", List.of("retrySave", "retryLoad"), root, bundle));
        assertTrue(early.getMessage().contains("Expected defeat"), early::getMessage);
    }

    @Test void isolatedEscapeKeepsDamageWithoutRewardsAndAllowsANewEnter() throws Exception {
        var pack = root.resolve("escape");
        StoryContentBundle.exportBundled(pack);
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules)
            .replace("\"id\": \"ambush\"", "\"id\": \"ambush\", \"escapeChance\": 100")
            .replaceFirst("\"speed\": 6", "\"speed\": 16"));
        var chapter = pack.resolve("content/chapter-01-map-content.properties");
        String key = "map.M01.event.east_exit_locked.";
        Files.writeString(chapter, Files.readString(chapter)
            .replace(key + "action.1.", key + "action.2.")
            .replace(key + "actions=1", key + "actions=2\n" + key + "action.1.type=BATTLE\n"
                + key + "action.1.encounter=ambush")
            .replace(key + "lock=PARTICIPANTS", key + "lock=ALL"));
        var lines = List.of("enter east_exit east_exit_locked", "drain", "escape ambush",
            "battleDelta FIGHT hp/char_a -5", "battleDelta REWARD xp/char_a 0",
            "battleDelta REWARD silver 0", "battleDelta REWARD bag/herb 0", "drain",
            "mode EXPLORING", "map M01", "saveReload", "vitals char_a 1 43 12",
            "enter east_exit east_exit_locked", "drain", "battle ambush",
            "battleDelta REWARD silver 12", "battleDelta REWARD xp/char_a 20",
            "battleDelta REWARD bag/herb 1", "drain", "saveReload");
        StoryReplay.run("escape.story", lines, root, StoryContentBundle.load(pack));
    }

    private Path phasePack() throws Exception {
        return phasePack(root.resolve("phase-test"));
    }

    static Path phasePack(Path pack) throws Exception {
        StoryContentBundle.exportBundled(pack);
        var rules = pack.resolve("content/encounters.json");
        String phases = """
            "id": "ambush", "phases": [
              {"id":"reinforce","message":"<Hold>","trigger":"ADD","target":"bandit","percent":50,
               "enemies":[{"id":"zz_guard","name":"Guard","hp":2,"mp":0,"attack":1,"defense":0,"speed":1}]},
              {"id":"final_form","trigger":"REPLACE","target":"bandit","percent":20,
               "restoreMp":1,"cleanse":"TEMPORARY",
               "enemies":[{"id":"last","name":"Last","hp":2,"mp":0,"attack":1,"defense":0,"speed":1}]}]
            """;
        Files.writeString(rules, Files.readString(rules).replace("\"id\": \"ambush\"", phases.strip()));
        var chapter = pack.resolve("content/chapter-01-map-content.properties");
        String key = "map.M01.event.east_exit_locked.";
        Files.writeString(chapter, Files.readString(chapter)
            .replace(key + "action.1.", key + "action.2.")
            .replace(key + "actions=1", key + "actions=2\n" + key + "action.1.type=BATTLE\n"
                + key + "action.1.encounter=ambush")
            .replace(key + "lock=PARTICIPANTS", key + "lock=ALL"));
        return pack;
    }

    @Test
    void phaseJsonRoundTripBrowserAndReplayCheckActualTurnNumbers() throws Exception {
        var bundle = StoryContentBundle.load(phasePack());
        var html = new StoryBrowser(bundle, StoryIndex.from(bundle), null).render();
        assertTrue(html.contains("阶段 <code>reinforce</code>"));
        assertTrue(html.contains("&lt;Hold&gt;"));
        assertTrue(html.contains("bandit HP ≤ 50%"));
        assertTrue(html.contains("final_form"));
        var lines = List.of("enter east_exit east_exit_locked", "drain", "battle ambush",
            "battlePhases reinforce@1,final_form@2", "battleDelta FIGHT mp/char_a -8",
            "battleDelta REWARD silver 12", "battleDelta REWARD xp/char_a 20",
            "battleDelta REWARD bag/herb 1", "drain", "saveReload");
        StoryReplay.run("phases.story", lines, root, bundle);
        var wrong = new ArrayList<>(lines);
        wrong.set(3, "battlePhases reinforce@1,final_form@3");
        var failure = assertThrows(AssertionError.class, () -> StoryReplay.run("wrong.story", wrong, root, bundle));
        assertTrue(failure.getMessage().contains("wrong.story:4"), failure::getMessage);
    }

    @Test
    void capturedPhaseSimulationMatchesLiveStoryWithoutAdvancingIt() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(phasePack()));
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        var game = p.game;
        var live = game.battle();
        var initial = live.combatants();
        var observed = new HashMap<String, BattleObservations.Source>();
        BattleObservations.observe(game, "isolated", Map.of("ambush", List.of("M01/east_exit_locked")), observed);
        var scenario = observed.get("ambush").scenario();
        assertEquals(2, scenario.phases().size());
        var policy = BattleSimulation.Policy.SKILL_PROBE_V1;
        var report = BattleSimulation.run(scenario, policy, 7, 10);
        assertEquals(BattleSimulation.End.VICTORY, report.end());
        assertEquals(3, report.rounds());
        assertEquals(report, BattleSimulation.run(scenario, policy, 7, 10));
        assertEquals(0, live.round());
        assertEquals(initial, live.combatants());
        assertNull(game.reward());
        p.resolveFight(true);
        var trace = report.turns().stream().filter(t -> t.enteredPhase() != null)
            .map(t -> t.enteredPhase() + "@" + t.result().round()).toList();
        assertEquals(List.of("reinforce@1", "final_form@2"), trace);
        assertEquals(p.phaseTrace, trace);
        assertEquals(live.combatants(), report.terminal());
        assertEquals(game.bag(), report.terminalBag());
        assertEquals(0, game.silver());
        assertEquals(0, game.experience());
    }

    @Test
    void pendingPhaseDiagnosticsCannotAdvanceTheBattle() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(phasePack()));
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        var game = p.game;
        game.resolveRound(List.of(com.valuetodays.rpgnext.core.battle.BattleEngine.Command
            .skill("char_a", "bandit", "slash")));
        var token = game.battle().pendingTransition();
        assertNotNull(token);
        assertEquals("<Hold>", game.battle().pendingMessage());
        var views = game.battle().combatants();
        var rows = StoryDiagnosis.front(game, game.runtime().movement().position("player"));
        assertTrue(rows.stream().anyMatch(s -> s.contains("Battle ambush round=1 pending=reinforce")));
        assertTrue(rows.stream().anyMatch(s -> s.startsWith("Combatant char_a ")));
        assertSame(token, game.battle().pendingTransition());
        assertEquals(views, game.battle().combatants());
    }

    @Test
    void phaseJsonRejectsLocalRewardsWithSourceLocation() throws Exception {
        var pack = phasePack();
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules).replace("\"restoreMp\":1", "\"silver\":99"));
        var failure = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
        assertTrue(failure.getMessage().contains("encounter.ambush.phase.final_form."), failure::getMessage);
    }

    private static String stagedPack(Path pack) throws Exception {
        return stagedPack(pack, false);
    }

    private static String stagedPack(Path pack, boolean explicitStart) throws Exception {
        StoryContentBundle.exportBundled(pack);
        Path file = pack.resolve("content/chapter-01-map-content.properties");
        String source = Files.readString(file).replace("story.tasks=", "story.tasks=probe,");
        var extra = new StringBuilder("""

            story.task.probe.name=Probe
            story.task.probe.main=false
            %s
            story.task.probe.stages=collect,route
            story.task.probe.stage.collect.rule=ALL
            story.task.probe.stage.collect.targets=a,b
            story.task.probe.stage.collect.a.done=probe_a
            story.task.probe.stage.collect.a.objective=Find A
            story.task.probe.stage.collect.b.done=probe_b
            story.task.probe.stage.collect.b.objective=Find B
            story.task.probe.stage.route.rule=ONE
            story.task.probe.stage.route.targets=east,west
            story.task.probe.stage.route.east.done=probe_east
            story.task.probe.stage.route.east.objective=Choose east
            story.task.probe.stage.route.west.done=probe_west
            story.task.probe.stage.route.west.objective=Choose west
            """.formatted(explicitStart ? "story.task.probe.start=probe_started"
                : "story.task.probe.start=\nstory.task.probe.failure=probe_failed"));
        var events = new ArrayList<String>();
        for (String edge : List.of("a0", "b0", "a2", "b1", "east3", "west3", explicitStart ? "started0" : "failed0")) {
            String id = "probe_" + edge;
            events.add(id);
            int mask = Character.digit(edge.charAt(edge.length() - 1), 10);
            var conditions = new StringJoiner(";");
            var guards = new StringJoiner(";");
            if (explicitStart) {
                conditions.add(edge.equals("started0") ? "TASK_STATE:probe:NOT_STARTED" : "TASK_STATE:probe:ACTIVE");
                if (!edge.equals("started0")) {
                    conditions.add("TASK_STAGE:probe:" + (mask == 3 ? 2 : 1));
                    mask |= 16;
                }
            }
            for (String flag : List.of("probe_a", "probe_b", "probe_east", "probe_west",
                    explicitStart ? "probe_started" : "probe_failed")) {
                boolean value = (mask & 1) != 0;
                conditions.add((value ? "FLAG_TRUE:" : "FLAG_FALSE:") + flag);
                guards.add(flag + ":" + value);
                mask >>= 1;
            }
            String actor = switch (edge) {
                case "a0", "a2", "east3" -> "net_mender";
                case "failed0", "started0" -> "porter";
                default -> "merchant";
            };
            String prefix = "map.M01.event." + id + ".";
            for (String line : List.of("triggers=ACTOR:" + actor, "conditions=" + conditions,
                    "actions=2", "action.1.type=SAY", "action.1.speaker=沈舟", "action.1.text=Probe",
                    "action.2.type=COMMIT_FLAGS", "action.2.expected=" + guards,
                    "action.2.updates=" + id.substring(0, id.length() - 1) + ":true",
                    "repeat=ONCE", "priority=200", "lock=ALL")) {
                extra.append(prefix).append(line).append('\n');
            }
        }
        String data = source.replace("map.M01.events=", "map.M01.events=" + String.join(",", events) + ",") + extra;
        Files.writeString(file, data);
        return data;
    }

    static StoryContentBundle rewardPack(Path pack) throws Exception {
        String data = stagedPack(pack).replace("map.M01.events=", "map.M01.events=probe_reward,") + """

            map.M01.event.probe_reward.triggers=ACTOR:porter
            map.M01.event.probe_reward.conditions=TASK_STATE:probe:COMPLETE;FLAG_FALSE:probe_paid
            map.M01.event.probe_reward.actions=2
            map.M01.event.probe_reward.action.1.type=SAY
            map.M01.event.probe_reward.action.1.speaker=沈舟
            map.M01.event.probe_reward.action.1.text=Reward
            map.M01.event.probe_reward.action.2.type=GAIN_MONEY
            map.M01.event.probe_reward.action.2.amount=17
            map.M01.event.probe_reward.action.2.expected=probe_paid:false
            map.M01.event.probe_reward.action.2.updates=probe_paid:true
            map.M01.event.probe_reward.repeat=ONCE
            map.M01.event.probe_reward.priority=210
            map.M01.event.probe_reward.lock=ALL
            """;
        Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), data);
        return StoryContentBundle.load(pack);
    }

    @Test void rejectedPayoutPreservesResourcesTaskAndOnceHistoryThenPaysOnce() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(rewardPack(root.resolve("payout")));
        p.talkActor("net_mender", "probe_a0");
        p.talkActor("merchant", "probe_b1");
        p.talkActor("net_mender", "probe_east3");
        p.approachActor("porter");
        var ready = p.game.snapshot();
        Path save = root.resolve("payout.save");
        SaveFile.write(save, ready);
        p.game.restore(new GameSave(ready.world(), ready.characters(), ready.bag(), GameSession.SILVER_LIMIT, ready.leaderScopes()));
        p.speed();
        var before = p.game.snapshot();
        p.talkActor("porter", "probe_reward");
        var rejected = p.game.snapshot();
        assertEquals(before.silver(), rejected.silver());
        assertEquals(before.bag(), rejected.bag());
        assertEquals(before.characters(), rejected.characters());
        assertEquals(before.world().flags(), rejected.world().flags());
        assertEquals(before.world().completedOnce(), rejected.world().completedOnce());
        assertEquals(before.world().completedPerLoad(), rejected.world().completedPerLoad());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertTrue(p.game.runtime().history().stream().anyMatch(t -> t.eventId().equals("probe_reward")
            && t.state() == com.valuetodays.rpgnext.core.event.EventScheduler.State.FAILED));

        p.game.restore(SaveFile.read(save));
        p.speed();
        p.talkActor("porter", "probe_reward");
        var paid = p.game.snapshot();
        assertEquals(ready.silver() + 17, paid.silver());
        assertTrue(paid.world().flags().get("probe_paid"));
        assertTrue(paid.world().completedOnce().contains(new EventKey("M01", "probe_reward")));
        assertEquals(1, p.game.drainResourceFeedback().size());
        SaveFile.write(save, paid);
        p.game.restore(SaveFile.read(save));
        p.speed();
        p.interactActor("porter");
        p.drain();
        assertEquals(paid.silver(), p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertTrue(p.game.runtime().history().stream().noneMatch(t -> t.eventId().equals("probe_reward")));
    }

    @Test void stagedWriterCannotSmuggleARewardIntoItsCommit() throws Exception {
        Path pack = root.resolve("mixed");
        String data = stagedPack(pack).replace("probe_a0.action.2.type=COMMIT_FLAGS",
            "probe_a0.action.2.type=GAIN_MONEY\nmap.M01.event.probe_a0.action.2.amount=17");
        Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), data);
        var error = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        assertTrue(cause.getMessage().contains("Unsafe staged task writer"), cause.getMessage());
    }

    @Test void stagedTaskDependenciesIncludeFailureAndBothBranches() throws Exception {
        var index = StoryIndex.from(rewardPack(root.resolve("dependencies")));
        var sources = index.incoming("M01/probe_reward").stream()
            .filter(link -> link.via().startsWith("任务状态 probe "))
            .map(StoryIndex.Link::from).collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("M01/probe_a0", "M01/probe_a2", "M01/probe_b0", "M01/probe_b1",
            "M01/probe_failed0", "M01/probe_east3", "M01/probe_west3"), sources);
    }

    @Test void stagedBrowserAndLiveFactsPreserveGroupingAndOrder() throws Exception {
        Path pack = root.resolve("staged-ui");
        stagedPack(pack);
        var bundle = StoryContentBundle.load(pack);
        var index = StoryIndex.from(bundle);
        var html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains("ALL　全部完成"));
        assertTrue(html.contains("ONE　互斥单选"));
        assertTrue(html.contains("失败　<button class='link' data-query='probe_failed'"));
        assertFalse(StoryAudit.check(bundle, index).stream().anyMatch(f -> f.code().equals("NO_PROGRESS")));
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.talkActor("merchant", "probe_b0");
        var before = p.game.snapshot();
        var rows = StoryDiagnosis.front(p.game, before.world().positions().get("merchant"));
        assertTrue(rows.contains("Task probe ACTIVE stage=1 pending=[probe_a]"));
        assertEquals(before, p.game.snapshot());
        p.talkActor("net_mender", "probe_a2");
        var ready = p.game.snapshot();
        assertTrue(StoryDiagnosis.front(p.game, ready.world().positions().get("net_mender"))
            .contains("Task probe ACTIVE stage=2 pending=[probe_east, probe_west]"));
        assertEquals(ready, p.game.snapshot());
    }

    @Test void stagedAuditFindsMissingSecondOrderDespiteIndividualWriters() throws Exception {
        Path pack = root.resolve("staged-gap");
        String source = stagedPack(pack).replace("probe_b0,probe_a2,", "probe_b0,")
            .replaceAll("(?m)^map[.]M01[.]event[.]probe_a2[.].*\\R?", "");
        Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), source);
        var bundle = StoryContentBundle.load(pack);
        var gaps = StoryAudit.check(bundle, StoryIndex.from(bundle)).stream()
            .filter(f -> f.code().equals("NO_PROGRESS")).toList();
        assertEquals(1, gaps.size());
        assertEquals("task/probe", gaps.getFirst().event());
        assertTrue(gaps.getFirst().detail().contains("[probe_b]"));
    }

    @Test void stagedRoutesReachSingleReceiptAcrossDiskReloads() throws Exception {
        var bundle = rewardPack(root.resolve("chain"));
        for (boolean a : List.of(true, false)) {
            for (boolean east : List.of(true, false)) {
                StoryReplay.run("chain.story", List.of("silver 0", "pending probe probe_a,probe_b",
                    a ? "talk net_mender probe_a0" : "talk merchant probe_b0", "drain", "saveReload",
                    a ? "talk merchant probe_b1" : "talk net_mender probe_a2", "drain", "saveReload",
                    "pending probe probe_east,probe_west", "state TASK_STAGE:probe:2 TRUE",
                    east ? "talk net_mender probe_east3" : "talk merchant probe_west3", "drain", "saveReload",
                    "flag probe_east " + east, "flag probe_west " + !east, "task probe COMPLETE",
                    "pending probe -", "flag probe_paid false", "silver 0", "talk porter probe_reward", "drain",
                    "complete probe_reward", "silver 17", "saveReload", "task probe COMPLETE",
                    "flag probe_paid true", "silver 17"), root, bundle);
            }
        }
    }

    @Test void failedSideTaskSurvivesMainRouteAndEndingReloadWithoutPayout() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(rewardPack(root.resolve("failure-ending")));
        p.talkActor("porter", "probe_failed0");
        p.roundTrip(root.resolve("failure.sav"));
        var chapter = new ChapterOnePlaythroughTest();
        chapter.directory = root;
        chapter.run(p, false, false, false);
        p.roundTrip(root.resolve("failure-ending.sav"));
        assertTrue(p.game.completed());
        assertTrue(p.game.storyTasks().stream().anyMatch(t -> t.id().equals("probe")
            && t.state() == com.valuetodays.rpgnext.core.content.StoryJournal.TaskState.FAILED));
        assertFalse(p.game.runtime().progress().flag("probe_paid"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "probe_reward")));
    }

    @Test void stagedAnyTargetsCloseOnEitherAlternativeAndRejectRollback() throws Exception {
        Path pack = root.resolve("alternative");
        String data = stagedPack(pack).replace("route.rule=ONE", "route.rule=ANY");
        Path file = pack.resolve("content/chapter-01-map-content.properties");
        Files.writeString(file, data);
        var bundle = StoryContentBundle.load(pack);
        for (boolean east : List.of(true, false)) {
            StoryReplay.run("alternative.story", List.of("talk net_mender probe_a0", "drain",
                "talk merchant probe_b1", "drain", "pending probe probe_east,probe_west",
                east ? "talk net_mender probe_east3" : "talk merchant probe_west3", "drain",
                "saveReload", "task probe COMPLETE", "pending probe -"), root, bundle);
        }
        String rollback = data.replace("probe_east3.action.2.updates=probe_east:true",
            "probe_east3.action.2.updates=probe_east:true;probe_a:false");
        assertNotEquals(data, rollback);
        Files.writeString(file, rollback);
        assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
    }

    @Test void stagedWriterRejectsContradictoryDirectTaskConditions() throws Exception {
        Path pack = root.resolve("contradictory");
        String source = stagedPack(pack);
        for (String guard : List.of("TASK_STAGE:probe:2", "TASK_STATE:probe:COMPLETE", "TASK_STATE:probe:FAILED")) {
            String broken = source.replace("probe_a0.conditions=", "probe_a0.conditions=" + guard + ";");
            assertNotEquals(source, broken);
            Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), broken);
            var error = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
            Throwable cause = error;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            assertTrue(cause.getMessage().contains("Contradictory staged task condition: probe_a0/probe"),
                cause.getMessage());
        }
    }

    @Test void stagedExplicitStartAndNoFailureRoundTripWithDirectConditions() throws Exception {
        Path pack = root.resolve("explicit-start");
        stagedPack(pack, true);
        var bundle = StoryContentBundle.load(pack);
        var findings = StoryAudit.check(bundle, StoryIndex.from(bundle));
        assertFalse(findings.stream().anyMatch(f -> f.code().equals("UNREACHABLE_TASK_WRITER")
            || f.code().equals("NO_PROGRESS")));
        StoryReplay.run("explicit-start.story", List.of("saveReload", "task probe NOT_STARTED", "pending probe -",
            "talk porter probe_started0", "drain", "saveReload", "task probe ACTIVE", "pending probe probe_a,probe_b",
            "talk net_mender probe_a0", "drain", "saveReload", "pending probe probe_b",
            "talk merchant probe_b1", "drain", "saveReload", "state TASK_STAGE:probe:2 TRUE",
            "talk net_mender probe_east3", "drain", "saveReload", "task probe COMPLETE", "pending probe -"),
            root, bundle);
    }

    @Test void unreachableWriterReportedEvenWhenAnotherRouteCompletes() throws Exception {
        Path pack = root.resolve("unreachable");
        String source = stagedPack(pack).replace("probe_a0,probe_b0,", "probe_a0,")
            .replaceAll("(?m)^map[.]M01[.]event[.]probe_b0[.].*\\R?", "");
        Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), source);
        var bundle = StoryContentBundle.load(pack);
        var findings = StoryAudit.check(bundle, StoryIndex.from(bundle));
        assertFalse(findings.stream().anyMatch(f -> f.code().equals("NO_PROGRESS")));
        var writers = findings.stream().filter(f -> f.code().equals("UNREACHABLE_TASK_WRITER")).toList();
        assertEquals(1, writers.size());
        assertEquals("M01/probe_a2", writers.getFirst().event());
        assertTrue(writers.getFirst().detail().contains("[probe_b]"));
        StoryReplay.run("remaining.story", List.of("talk net_mender probe_a0", "drain",
            "talk merchant probe_b1", "drain", "talk merchant probe_west3", "drain",
            "saveReload", "task probe COMPLETE"), root, bundle);
    }

    @Test void stagedSideTaskSupportsBothOrdersAndBothRoutesAcrossReload() throws Exception {
        Path pack = root.resolve("staged");
        stagedPack(pack);
        var bundle = StoryContentBundle.load(pack);
        for (boolean firstA : List.of(true, false)) {
            var lines = List.of("state TASK_STAGE:probe:1 TRUE", "pending probe probe_a,probe_b",
                firstA ? "talk net_mender probe_a0" : "talk merchant probe_b0", "drain", "saveReload",
                "state TASK_STAGE:probe:1 TRUE",
                firstA ? "pending probe probe_b" : "pending probe probe_a",
                firstA ? "talk merchant probe_b1" : "talk net_mender probe_a2", "drain", "saveReload",
                "state TASK_STAGE:probe:2 TRUE", "pending probe probe_east,probe_west",
                firstA ? "talk net_mender probe_east3" : "talk merchant probe_west3", "drain", "saveReload",
                "task probe COMPLETE", "pending probe -", "state TASK_STAGE:probe:2 FALSE",
                "flag probe_east " + firstA, "flag probe_west " + !firstA);
            StoryReplay.run("staged.story", lines, root, bundle);
        }
    }

    @Test void stagedHistoryRejectsMissingExtraAndIncompatibleWritersAtomically() throws Exception {
        Path pack = root.resolve("history");
        stagedPack(pack);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(pack));
        p.talkActor("net_mender", "probe_a0");
        p.talkActor("merchant", "probe_b1");
        var before = p.game.snapshot();
        var w = before.world();
        var missing = new HashSet<>(w.completedOnce());
        assertTrue(missing.remove(new EventKey("M01", "probe_b1")));
        var impossible = new HashSet<>(missing);
        impossible.add(new EventKey("M01", "probe_b0"));
        var extra = new HashSet<>(w.completedOnce());
        extra.add(new EventKey("M01", "probe_failed0"));
        for (var history : List.of(missing, impossible, extra)) {
            rejectSave(p, before, w.flags(), history);
        }
        var cleared = new HashMap<>(w.flags());
        cleared.remove("probe_b");
        rejectSave(p, before, cleared, w.completedOnce());
        p.talkActor("net_mender", "probe_east3");
    }

    private void rejectSave(ChapterOnePlaythroughTest.Playthrough p, GameSave before,
                            Map<String, Boolean> flags, Set<EventKey> history) throws Exception {
        var w = before.world();
        var world = new RuntimeCoordinator.Snapshot(w.mapId(), w.positions(), w.facing(),
            flags, history, w.completedPerLoad(), w.worldNpcs(), w.localRoutines(), w.variables());
        Path file = root.resolve("corrupt.save");
        SaveFile.write(file, new GameSave(world, before.characters(), before.bag(), before.silver(), before.leaderScopes()));
        var damaged = SaveFile.read(file);
        assertThrows(IllegalArgumentException.class, () -> p.game.restore(damaged));
        assertEquals(before, p.game.snapshot());
    }

    @Test void stagedBranchCanChangeOnlyByRestoringAnEarlierSave() throws Exception {
        Path pack = root.resolve("retry");
        stagedPack(pack);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(pack));
        p.talkActor("merchant", "probe_b0");
        p.talkActor("net_mender", "probe_a2");
        Path file = root.resolve("before-choice.save");
        SaveFile.write(file, p.game.snapshot());
        p.talkActor("net_mender", "probe_east3");
        var east = p.game.snapshot();
        for (String flag : List.of("probe_west", "probe_failed")) {
            var flags = new HashMap<>(east.world().flags());
            flags.put(flag, true);
            rejectSave(p, east, flags, east.world().completedOnce());
        }
        p.game.restore(SaveFile.read(file));
        p.speed();
        p.talkActor("merchant", "probe_west3");
        var west = p.game.snapshot().world();
        assertTrue(west.flags().get("probe_west"));
        assertFalse(west.flags().getOrDefault("probe_east", false));
        assertFalse(west.completedOnce().contains(new EventKey("M01", "probe_east3")));
    }

    @Test void stagedRepeatableAndPerLoadWritersDoNotNeedOnceHistory() throws Exception {
        Path pack = root.resolve("temporary");
        String source = stagedPack(pack)
            .replace("probe_a0.repeat=ONCE", "probe_a0.repeat=REPEATABLE")
            .replace("probe_b1.repeat=ONCE", "probe_b1.repeat=ONCE_PER_MAP_LOAD");
        Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), source);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(pack));
        p.talkActor("net_mender", "probe_a0");
        p.talkActor("merchant", "probe_b1");
        p.talkActor("net_mender", "probe_east3");
        var save = p.game.snapshot();
        assertFalse(save.world().completedOnce().contains(new EventKey("M01", "probe_a0")));
        assertFalse(save.world().completedOnce().contains(new EventKey("M01", "probe_b1")));
        Path file = root.resolve("temporary.save");
        SaveFile.write(file, save);
        p.game.restore(SaveFile.read(file));
        assertEquals(save.world().flags(), p.game.snapshot().world().flags());
    }

    @Test void stagedFailurePersistsWithoutCompletingTheTask() throws Exception {
        Path pack = root.resolve("failed");
        stagedPack(pack);
        StoryReplay.run("failed.story", List.of("talk porter probe_failed0", "drain", "saveReload",
            "task probe FAILED", "pending probe -", "state TASK_STATE:probe:FAILED TRUE", "state TASK_STAGE:probe:1 FALSE",
            "flag probe_a false"), root, StoryContentBundle.load(pack));
    }

    @Test void invalidStagedPacksCannotReplaceLoadedJournal() throws Exception {
        Path pack = root.resolve("bad");
        String source = stagedPack(pack);
        var loaded = StoryContentBundle.load(pack);
        var task = loaded.chapter().journal().tasks().getFirst();
        assertEquals(List.of("Find A", "Find B"), task.pending(Map.of()).stream().map(s -> s.objective()).toList());
        assertEquals("Find B", task.view(Map.of("probe_a", true)).objective());
        for (String broken : List.of(source + "\nstory.task.probe.steps=old\n",
                source.replace("probe.main=false", "probe.main=true"),
                source.replace("probe.failure=probe_failed", "probe.failure=never_written"),
                source.replace("route.rule=ONE", "route.rule=MAYBE"),
                source.replace("collect.b.done=probe_b", "collect.b.done=probe_a"),
                source.replace("probe_a0.action.2.updates=probe_a:true", "probe_a0.action.2.updates=probe_east:true"),
                source.replace("probe_east3.action.2.updates=probe_east:true",
                    "probe_east3.action.2.updates=probe_east:true;probe_west:true"))) {
            assertNotEquals(source, broken);
            Files.writeString(pack.resolve("content/chapter-01-map-content.properties"), broken);
            assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
            assertEquals(1, task.activeStage(Map.of()));
        }
    }
}
