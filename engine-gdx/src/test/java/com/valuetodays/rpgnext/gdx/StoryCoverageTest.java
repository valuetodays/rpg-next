package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.gdx.StoryCoverage.Metric.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryCoverageTest {
    @Test void eightRealJourneysRetainBranchAndDiskEvidence(@TempDir Path work) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var index = StoryIndex.from(bundle);
        var browser = StoryBrowser.bundled(work);
        var data = browser.coverage();
        String html = browser.render();
        ReplayExampleTest.checkReport(html);
        assertTrue(html.contains("M01/kite_repair_pay#4/cancel"));
        assertTrue(html.contains("读档检查点　9/9"));
        StoryBrowserTest.checkInChrome(work, html);
        assertEquals(index.nodes().size(), data.rows(EVENT).size());
        assertEquals("8/8", data.summary(MAP));
        assertEquals("9/9", data.summary(SAVE));
        assertEquals("5/5", data.summary(BATTLE));
        assertEquals("4/4", data.summary(BRANCH));
        assertEquals(Set.of("full"), data.rows(BRANCH).get("M01/kite_repair_pay#4/cancel"));
        assertEquals(StoryCoverage.ROUTES.keySet(), data.rows(EVENT).get("M01/chapter_finish"));
        assertEquals(Set.of("none"), data.rows(EVENT).get("M05/warehouse_battle_none"));
        assertEquals(Set.of("dock"), data.rows(EVENT).get("M05/warehouse_battle_dock"));
        assertEquals(Set.of("pharmacy"), data.rows(EVENT).get("M05/warehouse_battle_pharmacy"));
        assertTrue(data.rows(EVENT).get("M05/npc_club_defeated").isEmpty());
        assertFalse(data.rows(NPC).get("M02/innkeeper").isEmpty());
        assertTrue(data.count(TASK) > 0);
        assertTrue(data.rows(BRANCH).get("M01/chapter_finish#15/cancel").contains("both"));
        assertTrue(data.rows(BRANCH).get("M01/chapter_finish#15/confirm").contains("full"));
        for (var metric : StoryCoverage.Metric.values()) {
            System.out.println("NOT_OBSERVED " + metric + " " + data.rows(metric).entrySet().stream()
                .filter(e -> e.getValue().isEmpty()).map(java.util.Map.Entry::getKey).toList());
        }
        var warnings = StoryAudit.check(bundle, index);
        assertEquals(13, warnings.size());
        assertEquals(10, warnings.stream().filter(w -> w.code().equals("CYCLE")).count());
        assertEquals(3, warnings.stream().filter(w -> w.code().equals("NPC")).count());
        for (var w : warnings) {
            assertEquals(w.code().equals("NPC"), data.rows(EVENT).get(w.event()).isEmpty(), w.event());
            System.out.println("STORY_REVIEW " + w.code() + " " + w.event() + " " + data.rows(EVENT).get(w.event()));
        }
        assertTrue(html.contains("完成回执"));
        assertTrue(html.contains("片段·村中走访"));
        assertEquals(Set.of("none"), data.rows(EVENT).get("M03/pharmacy_evidence_after"));
        assertEquals(Set.of("none"), data.rows(EVENT).get("M04/dock_evidence_after"));
        assertEquals(Set.of("none"), data.rows(EVENT).get("M03/pharmacy_evidence_followup"));
        assertEquals(Set.of("none"), data.rows(EVENT).get("M04/dock_evidence_followup"));
        assertEquals(Set.of("none"), data.rows(EVENT).get("M05/warehouse_supply_chest"));
        assertEquals(Set.of("perimeter"), data.rows(EVENT).get("M05/npc_club_default"));
        // v22 review ledger. Reassess individual entries if reachability changes.
        assertEquals(Set.of(
            "M01/npc_liuqinghe_default",
            "M02/npc_innkeeper_default",
            "M02/npc_messenger_default",
            "M02/npc_xuyan_after_report",
            "M02/npc_xuyan_default",
            "M02/xuyan_interview_retry",
            "M03/next_day_visit_retry",
            "M03/npc_herbalist_default",
            "M03/npc_liuqinghe_default",
            "M03/npc_liuqinghe_treated",
            "M04/enter_warehouse_locked",
            "M04/npc_liuqinghe_default",
            "M04/thug_default",
            "M05/npc_club_defeated",
            "M05/npc_liuqinghe_default",
            "M05/npc_shortknife_default",
            "M05/npc_shortknife_defeated",
            "M07/npc_innkeeper_default",
            "M08/npc_liuqinghe_default"),
            data.rows(EVENT).entrySet().stream().filter(e -> e.getValue().isEmpty())
                .map(java.util.Map.Entry::getKey).collect(java.util.stream.Collectors.toSet()));
    }

    @Test void declaredEventsAndIdlePollingDoNotProduceCompletionEvidence() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var data = new StoryCoverage(bundle, StoryIndex.from(bundle));
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        var sample = data.new Sample("probe");
        sample.observe(p.game, "");
        sample.observe(p.game, "");
        assertEquals(1, data.count(MAP));
        assertEquals(0, data.count(EVENT));
        assertEquals(0, data.count(BATTLE));
        assertEquals(0, data.count(SAVE));
    }
}
