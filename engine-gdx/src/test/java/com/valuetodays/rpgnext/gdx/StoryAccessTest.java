package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.gdx.StoryAccess.Result.*;
import static com.valuetodays.rpgnext.gdx.StoryCoverage.Metric.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryAccessTest {
    @Test void wallsDiagonalsAutomaticRegionsAndAdditionalSpawnsAreDistinct() {
        var left = new TilePosition(0, 0);
        var gate = new TilePosition(1, 0);
        var right = new TilePosition(2, 0);
        var target = new TilePosition(3, 0);
        var corridor = Set.of(left, gate, right);
        var separated = new StoryAccess(Set.of(left), Set.of(left, right)::contains, Set.of());
        assertEquals(SEPARATED, separated.approach(Set.of(target)));
        assertEquals(SEPARATED, separated.approach(Set.of(new TilePosition(1, 1))));
        var gated = new StoryAccess(Set.of(left), corridor::contains, Set.of(gate));
        assertEquals(CROSSES_ENTER, gated.approach(Set.of(target)));
        assertEquals(CLEAR, gated.approach(Set.of(target, gate)));
        var secondDoor = new StoryAccess(Set.of(right, left), corridor::contains, Set.of(gate));
        assertEquals(CLEAR, secondDoor.approach(Set.of(target)));
    }

    @Test void actorAndCounterAreAuditedSeparatelyInBothPacks(@TempDir Path work) throws Exception {
        for (var bundle : List.of(StoryContentBundle.load((Path) null), IntegratedPlaytestTest.assembled(work))) {
            var index = StoryIndex.from(bundle);
            var risks = StoryAccess.check(bundle, index);
            assertTrue(risks.stream().anyMatch(r -> r.event().equals("M03/npc_herbalist_default")
                && r.result() == SEPARATED));
            assertTrue(risks.stream().anyMatch(r -> r.event().equals("M05/npc_shortknife_default")
                && r.result() == CROSSES_ENTER));
            assertFalse(risks.stream().anyMatch(r -> Set.of("M03/herbalist_shop",
                "M05/npc_club_default", "M09/npc_equipment_vendor_default").contains(r.event())));
            String html = new StoryBrowser(bundle, index, null).render();
            assertTrue(html.contains("地图交互复查"));
            for (var r : risks) {
                assertTrue(html.contains(StoryBrowser.esc(r.detail())));
                System.out.println("STORY_ACCESS " + bundle.manifest().revision() + " " + r);
            }
        }
    }

    @Test void candidateOnlyRemovesThreeUnobservedLinesAndRetainsAllRouteEvidence(@TempDir Path work)
        throws Exception {
        var source = StoryContentBundle.load((Path) null);
        var candidate = StoryCleanup.candidate(work.resolve("candidate"));
        var before = StoryIndex.from(source);
        var after = StoryIndex.from(candidate);
        assertEquals(131, before.nodes().size());
        assertEquals(128, after.nodes().size());
        assertEquals(StoryAudit.check(source, before).stream().filter(w -> !w.code().equals("NPC")).toList(),
            StoryAudit.check(candidate, after));
        var baseline = StoryCoverage.run(source, before, work.resolve("reference"));
        var result = StoryCoverage.run(candidate, after, work.resolve("trial"));
        for (var metric : StoryCoverage.Metric.values()) {
            var expected = new HashMap<>(baseline.rows(metric));
            if (metric == EVENT) {
                for (String key : StoryCleanup.REMOVED) {
                    assertEquals(Set.of(), expected.remove(key), key);
                }
            }
            assertEquals(expected, result.rows(metric), metric.name());
        }
        assertEquals("112/128", result.summary(EVENT));
        assertEquals("112/131", baseline.summary(EVENT));
        assertEquals("chapter-01-classified-v22", StoryContentBundle.load((Path) null).manifest().revision());
        System.out.println("STORY_CLEANUP_PASS " + candidate.manifest().revision() + " events="
            + result.summary(EVENT) + " links=" + after.links().size() + " warnings="
            + StoryAudit.check(candidate, after).size() + " access=" + StoryAccess.check(candidate, after).size());
    }
}
