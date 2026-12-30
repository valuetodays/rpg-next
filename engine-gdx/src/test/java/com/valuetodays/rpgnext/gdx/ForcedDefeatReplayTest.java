package com.valuetodays.rpgnext.gdx;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ForcedDefeatReplayTest {
    private static final String ENTER = "enter east_exit east_exit_locked";
    private static final String LOSS = "forcedDefeat ambush BASIC_V1 4 reinforce@2,final_form@3";
    @TempDir Path root;

    private StoryContentBundle duel() throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("duel"));
        var rules = pack.resolve("content/encounters.json");
        var data = Files.readString(rules);
        String last = "\"name\":\"Last\",\"hp\":2,\"mp\":0,\"attack\":1,";
        assertTrue(data.contains(last));
        Files.writeString(rules, data.replace(last, "\"name\":\"Last\",\"hp\":11,\"mp\":0,\"attack\":100,"));
        return StoryContentBundle.load(pack);
    }

    @Test
    void finalFormDefeatThenStrategyChangeRestoresDiskStateAndPaysOnce() throws Exception {
        StoryReplay.run("duel.story", List.of("retrySave", ENTER, "drain", LOSS,
            "mode TITLE", "retryLoad", "mode EXPLORING", "vitals char_a 1 48 12", "silver 0", "bag herb 2",
            ENTER, "drain", "forcedBattle ambush SKILL_PROBE_V1 3", "battlePhases reinforce@1,final_form@2",
            "battleDelta REWARD xp/char_a 20", "battleDelta REWARD silver 12", "battleDelta REWARD bag/herb 1",
            "battleDelta REWARD bag/coat 1", "drain", "saveReload", "silver 12", "bag herb 3", "bag coat 1"),
            root, duel());
    }

    @Test
    void secondFightLossRestoresOnlyTheMostRecentCheckpoint() throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("stress"));
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules).replaceFirst("\"speed\": 6", "\"speed\": 16")
            .replaceFirst("\"attack\": 8", "\"attack\": 15"));
        StoryReplay.run("stress.story", List.of("retrySave", ENTER, "drain",
            "forcedBattle ambush SKILL_PROBE_V1 3", "drain", "saveReload", "retrySave", ENTER, "drain",
            "forcedDefeat ambush SKILL_PROBE_V1 2 reinforce@1", "mode TITLE", "retryLoad",
            "vitals char_a 2 24 4", "bag herb 3", "silver 12", "saveReload", "vitals char_a 2 24 4"),
            root, StoryContentBundle.load(pack));
    }

    private void reject(StoryContentBundle bundle, String operation, String reason) {
        var failure = assertThrows(AssertionError.class, () -> StoryReplay.run("bad.story",
            List.of("retrySave", ENTER, "drain", operation, "retryLoad"), root, bundle));
        assertTrue(failure.getMessage().contains("bad.story:4"), failure::getMessage);
        assertTrue(failure.getMessage().contains(reason), failure::getMessage);
    }

    @Test
    void timeoutVictoryAndEarlierLossCannotStandInForExpectedRound() throws Exception {
        var bundle = duel();
        reject(bundle, LOSS.replace(" 4 ", " 3 "), "end=TIMEOUT");
        reject(bundle, LOSS.replace("BASIC_V1", "SKILL_PROBE_V1"), "end=VICTORY");
        reject(bundle, LOSS.replace(" 4 ", " 5 "), "Defeat round");
        reject(bundle, LOSS.replace(" 4 ", " 0 "), "Invalid forced battle round limit");
    }

    @Test
    void wrongPhaseOrderOrMissingCheckpointStopsReplay() throws Exception {
        var bundle = duel();
        reject(bundle, "forcedDefeat ambush BASIC_V1 4 final_form@3,reinforce@2", "Defeat phases");
        reject(bundle, "forcedDefeat ambush BASIC_V1 4 -", "Defeat phases");
        var missing = assertThrows(AssertionError.class, () -> StoryReplay.run("lost.story",
            List.of(ENTER, "drain", LOSS, "retryLoad"), root, bundle));
        assertTrue(missing.getMessage().contains("Missing retrySave"), missing::getMessage);
    }

    private static final String CAUSES = "battleCauses reinforce=THRESHOLD,final_form=LETHAL";

    @Test
    void titleKeepsOnlyDefeatTraceUntilRetry() throws Exception {
        StoryReplay.run("loss-causes.story", List.of("retrySave", ENTER, "drain", LOSS, "mode TITLE",
            CAUSES, "battlePhases reinforce@2,final_form@3", "retryLoad", "silver 0",
            ENTER, "drain", "forcedBattle ambush SKILL_PROBE_V1 3",
            "battlePhases reinforce@1,final_form@2", CAUSES, "battleDelta REWARD silver 12",
            "drain", "saveReload", "silver 12"), root, duel());
    }

    @Test
    void defendingUntilDefeatHasNoTransitions() throws Exception {
        StoryReplay.run("defend-causes.story", List.of("retrySave", ENTER, "drain", "defeat ambush",
            "battlePhases -", "mode TITLE", "battleCauses -", "retryLoad", "vitals char_a 1 48 12"),
            root, duel());
    }

    @Test
    void titleRejectsWrongCausesAndResourceReads() throws Exception {
        var bundle = duel();
        for (var op : List.of("battleCauses -", "battlePhases reinforce@1", "battleDelta REWARD silver 0",
                "drain", "saveReload", "silver 0")) {
            var failure = assertThrows(AssertionError.class, () -> StoryReplay.run("title.story",
                List.of("retrySave", ENTER, "drain", LOSS, op, "retryLoad"), root, bundle));
            assertTrue(failure.getMessage().contains("title.story:5 [TITLE]"), failure::getMessage);
            String expected = op.startsWith("battleCauses") || op.startsWith("battlePhases")
                ? "reinforce" : "Expected retryLoad";
            assertTrue(failure.getMessage().contains(expected), failure::getMessage);
        }
    }

    @Test
    void readOnlyAssertionsCannotReplaceRetryOrSurviveIt() throws Exception {
        var bundle = duel();
        var missing = assertThrows(AssertionError.class, () -> StoryReplay.run("missing.story",
            List.of("retrySave", ENTER, "drain", LOSS, CAUSES), root, bundle));
        assertTrue(missing.getMessage().contains("Expected retryLoad"), missing::getMessage);
        for (var op : List.of(CAUSES, "battlePhases reinforce@2,final_form@3")) {
            var stale = assertThrows(AssertionError.class, () -> StoryReplay.run("stale.story",
                List.of("retrySave", ENTER, "drain", LOSS, "retryLoad", op), root, bundle));
            assertTrue(stale.getMessage().contains("Expected adjacent battle"), stale::getMessage);
        }
    }

    @Test
    void simulationRecordsCausesBeforeConfirmationEvenAtRoundLimit() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(duel());
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        var observed = new java.util.HashMap<String, BattleObservations.Source>();
        BattleObservations.observe(p.game, "isolated", java.util.Map.of("ambush", List.of("M01/east_exit_locked")), observed);
        var scenario = observed.get("ambush").scenario();
        var policy = BattleSimulation.Policy.BASIC_V1;
        var shortRun = BattleSimulation.run(scenario, policy, 7, 2);
        var loss = BattleSimulation.run(scenario, policy, 7, 4);
        assertEquals(BattleSimulation.End.TIMEOUT, shortRun.end());
        assertEquals(BattleSimulation.End.DEFEAT, loss.end());
        assertEquals(loss.turns().subList(0, 2), shortRun.turns());
        assertNull(loss.turns().getFirst().cause());
        assertNull(loss.turns().getLast().cause());
        var trace = loss.turns().stream().filter(t -> t.enteredPhase() != null)
            .map(t -> t.enteredPhase() + "=" + t.cause()).toList();
        assertEquals(CAUSES, "battleCauses " + String.join(",", trace));
        assertEquals(0, p.game.battle().round());
    }
}
