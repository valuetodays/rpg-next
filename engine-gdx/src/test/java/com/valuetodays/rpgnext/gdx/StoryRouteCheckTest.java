package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class StoryRouteCheckTest {
    @TempDir Path root;

    private StoryContentBundle fixture(int fee, int herbs) throws Exception {
        var pack = root.resolve("pack");
        String raw = StoryVerificationTest.stagedPack(pack, true);
        var file = pack.resolve("content/chapter-01-map-content.properties");
        var anchor = StoryContentBundle.load(pack).chapter().catalog().map("M01").npcSpawns().get("zhou");
        String ring = "%d,%d;%d,%d;%d,%d;%d,%d".formatted(anchor.x() - 1, anchor.y(), anchor.x() + 1, anchor.y(),
            anchor.x(), anchor.y() - 1, anchor.x(), anchor.y() + 1);
        var text = raw.replace("map.M01.events=", "map.M01.events=trial_fund,trial_pay,trial_open_gate,")
            .replace("probe_west3.triggers=ACTOR:merchant", "probe_west3.triggers=ACTOR:net_mender")
            .replace("probe_east3.triggers=ACTOR:net_mender", "probe_east3.triggers=ACTOR:zhou")
            .replace("probe_east3.conditions=", "probe_east3.conditions=FLAG_TRUE:trial_paid;") + """

            map.M01.obstacles=trial
            map.M01.obstacle.trial.tiles=%s
            map.M01.obstacle.trial.flag=trial_open
            map.M01.obstacle.trial.blockedWhen=false
            map.M01.event.trial_fund.triggers=ACTOR:porter
            map.M01.event.trial_fund.conditions=TASK_STAGE:probe:2
            map.M01.event.trial_fund.actions=2
            map.M01.event.trial_fund.action.1.type=SAY
            map.M01.event.trial_fund.action.1.speaker=测试
            map.M01.event.trial_fund.action.1.text=领取十两。
            map.M01.event.trial_fund.action.2.type=GAIN_MONEY
            map.M01.event.trial_fund.action.2.amount=10
            map.M01.event.trial_fund.repeat=ONCE
            map.M01.event.trial_fund.priority=650
            map.M01.event.trial_fund.lock=ALL
            map.M01.event.trial_pay.triggers=ACTOR:merchant
            map.M01.event.trial_pay.conditions=TASK_STAGE:probe:2
            map.M01.event.trial_pay.actions=2
            map.M01.event.trial_pay.action.1.type=SAY
            map.M01.event.trial_pay.action.1.speaker=测试
            map.M01.event.trial_pay.action.1.text=交付过路费和草药。
            map.M01.event.trial_pay.action.2.type=RESOURCE_TRANSACTION
            map.M01.event.trial_pay.action.2.operation.1.type=SPEND_MONEY
            map.M01.event.trial_pay.action.2.operation.1.amount=%d
            map.M01.event.trial_pay.action.2.operation.2.type=TAKE_ITEM
            map.M01.event.trial_pay.action.2.operation.2.item=herb
            map.M01.event.trial_pay.action.2.operation.2.quantity=%d
            map.M01.event.trial_pay.action.2.expected=trial_paid:false
            map.M01.event.trial_pay.action.2.updates=trial_paid:true
            map.M01.event.trial_pay.repeat=ONCE
            map.M01.event.trial_pay.priority=650
            map.M01.event.trial_pay.lock=ALL
            map.M01.event.trial_open_gate.triggers=ACTOR:porter
            map.M01.event.trial_open_gate.conditions=FLAG_TRUE:trial_paid
            map.M01.event.trial_open_gate.actions=2
            map.M01.event.trial_open_gate.action.1.type=SAY
            map.M01.event.trial_open_gate.action.1.speaker=测试
            map.M01.event.trial_open_gate.action.1.text=开门。
            map.M01.event.trial_open_gate.action.2.type=SET_OBSTACLE
            map.M01.event.trial_open_gate.action.2.obstacle=trial
            map.M01.event.trial_open_gate.action.2.blocked=false
            map.M01.event.trial_open_gate.repeat=ONCE
            map.M01.event.trial_open_gate.priority=651
            map.M01.event.trial_open_gate.lock=ALL
            """.formatted(ring, fee, herbs);
        Files.writeString(file, text);
        return StoryContentBundle.load(pack);
    }

    private static ArrayList<String> funded() {
        return new ArrayList<>(List.of("routeCheck trial_pay TASK_STAGE probe",
            "talk porter probe_started0", "drain", "talk net_mender probe_a0", "drain",
            "pending probe probe_b", "routeCheck trial_pay TASK_STAGE probe",
            "talk merchant probe_b1", "drain", "state TASK_STAGE:probe:2 TRUE",
            "routeCheck trial_pay INSUFFICIENT_MONEY 2.operation.1", "routeCheck probe_east3 FLAG trial_paid",
            "talk porter trial_fund", "drain", "silver 10", "bag herb 2", "saveReload"));
    }

    @Test
    void paymentAndOpeningActuallyMakeTheEastBranchPlayable() throws Exception {
        var lines = funded();
        lines.addAll(List.of("routeCheck trial_pay CLEAR -", "talk merchant trial_pay", "drain",
            "transaction trial_pay SUCCESS", "silver 0", "bag herb 1", "flag trial_paid true",
            "routeCheck trial_pay USED ONCE", "saveReload", "obstacle M01 trial BLOCKED",
            "routeCheck probe_east3 OBSTACLE trial", "routeCheck trial_open_gate CLEAR -",
            "talk porter trial_open_gate", "drain", "obstacleResult trial_open_gate SUCCESS",
            "saveReload", "obstacle M01 trial OPEN", "routeCheck probe_east3 CLEAR -",
            "talk zhou probe_east3", "drain", "complete probe_east3", "saveReload",
            "task probe COMPLETE", "flag probe_east true", "flag probe_west false"));
        StoryReplay.run("east.story", lines, root, fixture(10, 1));
    }

    @Test
    void oneSilverShortBlocksThePaymentButNotTheQuest() throws Exception {
        var lines = funded();
        lines.addAll(List.of("routeCheck trial_pay INSUFFICIENT_MONEY 2.operation.1",
            "talk merchant trial_pay", "drain", "transaction trial_pay FAILED",
            "saveReload", "silver 10", "bag herb 2", "flag trial_paid false",
            "routeCheck trial_pay INSUFFICIENT_MONEY 2.operation.1", "obstacle M01 trial BLOCKED",
            "routeCheck trial_open_gate FLAG trial_paid", "pending probe probe_east,probe_west",
            "routeCheck npc_merchant_default SHADOWED trial_pay", "routeCheck probe_west3 CLEAR -",
            "talk net_mender probe_west3", "drain", "complete probe_west3", "saveReload",
            "task probe COMPLETE", "flag probe_east false", "flag probe_west true"));
        StoryReplay.run("short.story", lines, root, fixture(11, 1));
    }

    @Test
    void secondFeeRejectionIsReadOnlyAndMatchesTheRealTransaction() throws Exception {
        var bundle = fixture(10, 3);
        var p = new Playthrough(bundle);
        p.talkActor("porter", "probe_started0");
        p.talkActor("net_mender", "probe_a0");
        p.talkActor("merchant", "probe_b1");
        p.talkActor("porter", "trial_fund");
        var before = p.game.snapshot();
        var history = List.copyOf(p.game.runtime().history());
        var result = StoryRouteCheck.inspect(p.game, "trial_pay");
        assertEquals("INSUFFICIENT_ITEM", result.code());
        assertEquals("2.operation.2", result.key());
        assertTrue(result.detail().contains("TAKE_ITEM herb 3 bag=2"), result::toString);
        assertEquals(before, p.game.snapshot());
        assertEquals(history, List.copyOf(p.game.runtime().history()));
        p.talkActor("merchant", "trial_pay");
        assertEquals("FAILED", StoryDiagnosis.latestTransaction(p.game, "trial_pay").outcome().name());
        assertEquals(before.silver(), p.game.silver());
        assertEquals(before.bag(), p.game.bag());
        assertEquals(before.world().flags(), p.game.snapshot().world().flags());
        assertEquals(before.world().completedOnce(), p.game.snapshot().world().completedOnce());
    }

    @Test
    void unsupportedTriggerAndWrongExpectationsNeverPassAsClear() throws Exception {
        var bundle = fixture(10, 1);
        StoryReplay.run("uncertain.story", List.of("routeCheck enter_home REPLAY TRIGGER"), root, bundle);
        for (var line : List.of("routeCheck missing CLEAR -", "routeCheck enter_home CLEAR -",
                "routeCheck trial_pay TASK_STAGE other", "routeCheck trial_pay TASK_STAGE")) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("wrong.story", List.of("# route", line), root, bundle));
            assertTrue(error.getMessage().contains("wrong.story:2 [M01] " + line), error::getMessage);
        }
    }
}
