package com.valuetodays.rpgnext.gdx;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StoryBattleRiskTest {
    @TempDir Path root;

    private static List<StoryAudit.Finding> risks(StoryContentBundle bundle) {
        return StoryBattleRisk.check(bundle, StoryIndex.from(bundle));
    }

    @Test
    void formalRiskInventoryKeepsBattleRewardsOutOfExactCredits() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var rows = risks(bundle);
        assertEquals(rows, risks(bundle));
        assertTrue(rows.stream().anyMatch(f -> f.event().equals("M01/kite_child_return")
            && f.code().equals("SILVER_ROOM") && f.detail().contains("9999994")));
        assertTrue(rows.stream().noneMatch(f -> f.code().equals("SILVER_BLOCKED")
            || f.code().equals("SILVER_GATE") || f.code().equals("SILVER_COST")));
        System.out.println("F23_RISK revision=" + bundle.manifest().revision() + " count=" + rows.size());
        rows.forEach(row -> System.out.println("F23_RISK " + row));
    }

    private List<StoryAudit.Finding> payout(String name, String condition, String amount) throws Exception {
        Path pack = root.resolve(name);
        StoryVerificationTest.rewardPack(pack);
        var chapter = pack.resolve("content/chapter-01-map-content.properties");
        String data = Files.readString(chapter)
            .replace("story.task.main.patient.done=child_helped", "story.task.main.patient.done=probe_paid")
            .replace("probe_reward.conditions=", "probe_reward.conditions=" + condition + ";")
            .replace("probe_reward.action.2.amount=17", "probe_reward.action.2.amount=" + amount);
        Files.writeString(chapter, data);
        var bundle = StoryContentBundle.load(pack);
        return risks(bundle).stream().filter(row -> row.event().equals("M01/probe_reward")).toList();
    }

    @Test
    void directMoneyBoundsDistinguishBlockedConditionalAndExactFit() throws Exception {
        var blocked = payout("blocked", "MONEY_AT_LEAST:9999983", "17").getFirst();
        assertEquals("SILVER_BLOCKED", blocked.code());
        assertTrue(blocked.detail().contains("主线写入 [probe_paid]"), blocked::detail);
        assertEquals("SILVER_ROOM", payout("maybe", "MONEY_AT_LEAST:9999982", "17").getFirst().code());
        assertTrue(payout("fits", "MONEY_BELOW:9999983", "17").isEmpty());
        assertEquals("SILVER_GATE", payout("gate", "MONEY_AT_LEAST:10000000", "17").getFirst().code());
        assertEquals("SILVER_BLOCKED", payout("large", "MONEY_AT_LEAST:1", Long.toString(Long.MAX_VALUE))
            .getFirst().code());
    }

    @Test
    void transactionAndChestReportOperandLocationsWithoutOverflow() throws Exception {
        var pack = root.resolve("operands");
        StoryVerificationTest.rewardPack(pack);
        var chapter = pack.resolve("content/chapter-01-map-content.properties");
        String prefix = "map.M01.event.probe_reward.action.2.";
        var data = Files.readString(chapter)
            .replace(prefix + "type=GAIN_MONEY", prefix + "type=RESOURCE_TRANSACTION\n"
                + prefix + "operation.1.type=SPEND_MONEY")
            .replace(prefix + "amount=17", prefix + "operation.1.amount=10000000")
            .replace("warehouse_supply_chest.action.1.silver=0", "warehouse_supply_chest.action.1.silver=10000000");
        Files.writeString(chapter, data);
        var rows = risks(StoryContentBundle.load(pack));
        assertTrue(rows.stream().anyMatch(f -> f.event().equals("M01/probe_reward")
            && f.code().equals("SILVER_COST") && f.detail().contains(".operation.1")));
        assertTrue(rows.stream().anyMatch(f -> f.event().equals("M05/warehouse_supply_chest")
            && f.code().equals("SILVER_BLOCKED")));
    }

    @Test
    void phaseAuditUsesIntegerCutoffsAndKeepsLethalTransitionsLegal() throws Exception {
        Path pack = StoryVerificationTest.phasePack(root.resolve("cutoffs"));
        var rules = pack.resolve("content/encounters.json");
        String original = Files.readString(rules);
        assertTrue(risks(StoryContentBundle.load(pack)).stream().noneMatch(f -> f.code().startsWith("PHASE_")));
        Files.writeString(rules, original.replace("\"percent\":20", "\"percent\":49"));
        var bundle = StoryContentBundle.load(pack);
        var rows = risks(bundle);
        assertTrue(rows.stream().anyMatch(f -> f.code().equals("PHASE_ALREADY_MET")
            && f.detail().contains("ambush/final_form bandit HP ≤ 11")));
        var html = new StoryBrowser(bundle, StoryIndex.from(bundle), null).render();
        assertTrue(html.contains("PHASE_ALREADY_MET"));
        Files.writeString(rules, original.replace("\"percent\":20", "\"percent\":1"));
        var lethal = StoryContentBundle.load(pack);
        assertTrue(risks(lethal).stream().anyMatch(f -> f.code().equals("PHASE_LETHAL_ONLY")));
        StoryReplay.run("lethal.story", List.of("enter east_exit east_exit_locked", "drain",
            "forcedBattle ambush SKILL_PROBE_V1 3", "battlePhases reinforce@1,final_form@2", "drain"), root, lethal);
    }

    @Test
    void replacedTargetFailsAtLoadBeforeRiskReview() throws Exception {
        Path pack = StoryVerificationTest.phasePack(root.resolve("removed"));
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules).replace("\"trigger\":\"ADD\"", "\"trigger\":\"REPLACE\""));
        var error = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
        assertTrue(error.getMessage().contains("final_form: unknown threshold target bandit"), error::getMessage);
    }

    private StoryContentBundle attrition(String name, int attack, boolean escape) throws Exception {
        Path pack = StoryVerificationTest.phasePack(root.resolve(name));
        var rules = pack.resolve("content/encounters.json");
        String data = Files.readString(rules).replaceFirst("\"speed\": 6", "\"speed\": 16")
            .replaceFirst("\"attack\": 8", "\"attack\": " + attack);
        if (escape) {
            data = data.replace("\"id\": \"ambush\"", "\"id\": \"ambush\", \"escapeChance\": 100");
        }
        Files.writeString(rules, data);
        return StoryContentBundle.load(pack);
    }

    @Test
    void consecutiveMandatoryBattlesExposeCarryOverLossWithOneStatControl() throws Exception {
        var route = new ArrayList<String>();
        for (int fight = 0; fight < 2; fight++) {
            route.addAll(List.of("enter east_exit east_exit_locked", "drain",
                "forcedBattle ambush SKILL_PROBE_V1 8", "battlePhases reinforce@1,final_form@2",
                "battleDelta REWARD silver 12", "drain", "saveReload"));
        }
        var stress = attrition("stress", 15, false);
        StoryReplay.run("one.story", route.subList(0, 7), root, stress);
        var failure = assertThrows(AssertionError.class, () -> StoryReplay.run("two.story", route, root, stress));
        assertTrue(failure.getMessage().contains("two.story:10"), failure::getMessage);
        assertTrue(failure.getMessage().contains("end=DEFEAT"), failure::getMessage);
        assertTrue(failure.getMessage().contains("hp/char_a=24"), failure::getMessage);
        assertTrue(failure.getMessage().contains("hp/char_a=0"), failure::getMessage);
        System.out.println("F23_ATTRITION " + failure.getMessage());
        route.add("silver 24");
        StoryReplay.run("control.story", route, root, attrition("control", 14, false));
    }

    @Test
    void roundLimitAndOptionalEncountersNeverCountAsForcedDefeats() throws Exception {
        var lines = List.of("enter east_exit east_exit_locked", "drain", "forcedBattle ambush SKILL_PROBE_V1 1");
        var timeout = assertThrows(AssertionError.class, () ->
            StoryReplay.run("timeout.story", lines, root, attrition("timeout", 8, false)));
        assertTrue(timeout.getMessage().contains("end=TIMEOUT"), timeout::getMessage);
        var optional = assertThrows(AssertionError.class, () ->
            StoryReplay.run("optional.story", lines, root, attrition("optional", 8, true)));
        assertTrue(optional.getMessage().contains("non-escapable"), optional::getMessage);
    }

    private String mismatch(StoryContentBundle bundle, String command) {
        var error = assertThrows(AssertionError.class, () -> StoryReplay.run("mismatch.story",
            List.of("enter east_exit east_exit_locked", "drain", command), root, bundle));
        String message = error.getMessage();
        assertTrue(message.contains("mismatch.story:3"), message);
        for (var label : List.of(" before={", " terminal={")) {
            assertTrue(message.contains(label), message);
            int start = message.indexOf(label) + label.length();
            var entries = message.substring(start, message.indexOf('}', start)).split(", ");
            var keys = java.util.Arrays.stream(entries).map(e -> e.substring(0, e.indexOf('='))).toList();
            assertEquals(keys.stream().distinct().sorted().toList(), keys);
            assertTrue(keys.containsAll(List.of("hp/char_a", "mp/char_a", "level/char_a", "xp/char_a",
                "silver", "bag/herb")), message);
        }
        return message;
    }

    @Test
    void timeoutShowsStableSnapshotsAndOnlyConfirmedCauses() throws Exception {
        var bundle = attrition("repeat", 8, false);
        String command = "forcedBattle ambush SKILL_PROBE_V1 1";
        var message = mismatch(bundle, command);
        assertEquals(message, mismatch(bundle, command));
        assertTrue(message.contains("end=TIMEOUT rounds=1 phases=[reinforce@1] expected=VICTORY"), message);
        assertTrue(message.contains("causes=[reinforce=THRESHOLD]"), message);
        assertTrue(message.contains("mp/char_a=12"), message);
        assertTrue(message.contains("mp/char_a=9"), message);
    }

    @Test
    void unexpectedVictoryReportsPreRewardState() throws Exception {
        var message = mismatch(attrition("win", 8, false), "forcedDefeat ambush SKILL_PROBE_V1 3 -");
        assertTrue(message.contains("end=VICTORY"), message);
        assertTrue(message.contains("causes=[reinforce=THRESHOLD, final_form=LETHAL]"), message);
        var terminal = message.substring(message.indexOf(" terminal="));
        assertTrue(terminal.contains("silver=0"), terminal);
        assertTrue(terminal.contains("xp/char_a=0"), terminal);
        assertTrue(terminal.contains("bag/herb=2"), terminal);
    }

    @Test
    void earlyDefeatReportsRoundAndEmptyTrace() throws Exception {
        var message = mismatch(attrition("early", 100, false), "forcedDefeat ambush BASIC_V1 2 -");
        assertTrue(message.contains("end=DEFEAT rounds=1 phases=[] Defeat round"), message);
        assertTrue(message.contains("causes=[]"), message);
        assertTrue(message.contains("hp/char_a=48"), message);
        assertTrue(message.contains("hp/char_a=0"), message);
    }

    @Test
    void wrongDefeatPhaseDoesNotInventATransition() throws Exception {
        var message = mismatch(attrition("phase", 100, false), "forcedDefeat ambush BASIC_V1 1 reinforce@1");
        assertTrue(message.contains("Defeat phases"), message);
        assertTrue(message.contains("phases=[]"), message);
        assertTrue(message.contains("causes=[]"), message);
    }
}
