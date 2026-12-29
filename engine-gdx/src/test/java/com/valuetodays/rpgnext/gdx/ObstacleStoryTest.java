package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ObstacleStoryTest {
    @TempDir Path root;

    static StoryContentBundle fixture(boolean blockedWhen, boolean requested) throws Exception {
        return fixture(blockedWhen, requested, "10,17;11,17");
    }

    static StoryContentBundle fixture(boolean blockedWhen, boolean requested, String tiles) throws Exception {
        return WhenIntegrationTest.fixture(text -> text.replace("map.M01.events=", "map.M01.events=trial_gate,gate_report,")
            + "\n" + """
            map.M01.obstacles=trial
            map.M01.obstacle.trial.tiles=%s
            map.M01.obstacle.trial.flag=trial_open
            map.M01.obstacle.trial.blockedWhen=%s
            map.M01.event.trial_gate.triggers=ACTOR:zhou
            map.M01.event.trial_gate.conditions=
            map.M01.event.trial_gate.actions=2
            map.M01.event.trial_gate.action.1.type=CONFIRM
            map.M01.event.trial_gate.action.1.prompt=操作栅栏吗？
            map.M01.event.trial_gate.action.2.type=SET_OBSTACLE
            map.M01.event.trial_gate.action.2.obstacle=trial
            map.M01.event.trial_gate.action.2.blocked=%s
            map.M01.event.trial_gate.repeat=ONCE
            map.M01.event.trial_gate.priority=210
            map.M01.event.trial_gate.lock=ALL
            map.M01.event.gate_report.triggers=ACTOR:zhou
            map.M01.event.gate_report.conditions=FLAG_TRUE:trial_open
            map.M01.event.gate_report.actions=1
            map.M01.event.gate_report.action.1.type=SAY
            map.M01.event.gate_report.action.1.speaker=周师傅
            map.M01.event.gate_report.action.1.text=已经办好了。
            map.M01.event.gate_report.repeat=REPEATABLE
            map.M01.event.gate_report.priority=200
            map.M01.event.gate_report.lock=ALL
            """.formatted(tiles, blockedWhen, requested));
    }

    @Test void dependenciesUseFlagPolarityAndAuditRecognizesCollisionReads() throws Exception {
        for (boolean polarity : List.of(true, false)) {
            var bundle = fixture(polarity, polarity);
            var index = StoryIndex.from(bundle);
            assertEquals(List.of(new StoryIndex.Flag("trial_open", true)), index.nodes().get("M01/trial_gate").writes());
            assertTrue(index.incoming("M01/gate_report").stream().anyMatch(link -> link.from().equals("M01/trial_gate")));
            assertFalse(StoryAudit.check(bundle, index).stream().anyMatch(f ->
                f.code().equals("SOURCE") && f.event().equals("M01/gate_report")));
            var html = new StoryBrowser(bundle, index, null).render();
            assertTrue(html.contains("SET_OBSTACLE") && html.contains("trial_open") && html.contains("潜在通路"));
        }
        var shut = fixture(false, true);
        var index = StoryIndex.from(shut);
        assertEquals(List.of(new StoryIndex.Flag("trial_open", false)), index.nodes().get("M01/trial_gate").writes());
        assertTrue(StoryAudit.check(shut, index).stream().anyMatch(f -> f.code().equals("NO_OPENER")));
    }

    @Test void realReplayRequiresActualActionAndPreservesOnceOnCancel() throws Exception {
        var bundle = fixture(false, false);
        StoryReplay.run("gate", List.of("obstacle M01 trial BLOCKED", "talk zhou trial_gate",
            "choose cancel", "drain", "obstacle M01 trial BLOCKED", "talk zhou trial_gate",
            "choose confirm", "drain", "obstacleResult trial_gate SUCCESS", "obstacle M01 trial OPEN",
            "flag trial_open true", "talk zhou gate_report", "drain"), root, bundle);
        for (var wrong : List.of("obstacle M01 trial OPEN", "obstacle M01 missing BLOCKED",
            "obstacle M02 trial BLOCKED", "obstacleResult trial_gate SUCCESS", "obstacle M01 trial false")) {
            assertThrows(AssertionError.class, () -> StoryReplay.run("bad", List.of(wrong), root, bundle));
        }
    }

    @Test void liveScanDetectsSeparationThatStaticGeometryCannotSee() throws Exception {
        var bundle = fixture(false, false, "8,17;10,17;9,16;9,18");
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        assertEquals(new TilePosition(9, 17), p.player());
        assertTrue(StoryAccess.check(bundle, StoryIndex.from(bundle)).stream()
            .noneMatch(risk -> risk.event().equals("M01/trial_gate")
                && risk.result() == StoryAccess.Result.SEPARATED));
        var scan = StoryDiagnosis.scan(p.game);
        assertTrue(scan.entrySet().stream().anyMatch(e -> e.getKey().startsWith("M01/trial_gate ")
            && e.getValue().startsWith("SEPARATED")), scan::toString);
    }

    @Test void liveDiagnosticsReadEffectiveObstacleWithoutMutatingSession() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(fixture(false, false));
        var target = new TilePosition(10, 17);
        var before = p.game.snapshot();
        assertTrue(p.game.runtime().map().collision().isWalkable(target));
        assertFalse(p.game.runtime().movement().isWalkable(target));
        assertTrue(StoryDiagnosis.front(p.game, target).stream().anyMatch(s ->
            s.contains("trial BLOCKED") && s.contains("AHEAD")));
        assertFalse(StoryDiagnosis.scan(p.game).isEmpty());
        assertEquals(before, p.game.snapshot());
    }
}
