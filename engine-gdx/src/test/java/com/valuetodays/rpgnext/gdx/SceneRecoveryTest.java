package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventScheduler.Outcome;
import com.valuetodays.rpgnext.core.event.EventScheduler.State;
import com.valuetodays.rpgnext.core.event.EventScheduler.Trace;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F26. A fixture-only guard is released by a normal conversation, never by editing progress. */
class SceneRecoveryTest {
    private enum Gate { NONE, BEFORE, AFTER }

    private static final String SOURCE = "xuyan_interview";
    private static final String VISIT = "next_day_visit";
    private static final List<String> COMMIT = List.of(
        "child_revisited", "xuyan_interviewed", "healer_joined", "investigation_open");

    @TempDir Path root;

    private StoryContentBundle bundle(Gate gate) throws Exception {
        var pack = root.resolve(gate.name());
        StoryContentBundle.exportBundled(pack);
        if (gate != Gate.NONE) {
            var path = pack.resolve("content/chapter-01-map-content.properties");
            String writer = gate == Gate.BEFORE ? "map.M02.event.npc_innkeeper_after_rescue."
                : "map.M03.event.npc_fever_child_treated.";
            String visit = "map.M03.event.next_day_visit.";
            String key = visit + (gate == Gate.BEFORE ? "conditions=" : "action.20.expected=");
            String guard = gate == Gate.BEFORE ? "FLAG_TRUE:trial_ready;" : "trial_ready:true;";
            String data = Files.readString(path);
            assertFalse(data.contains("trial_ready"));
            assertTrue(data.contains(writer + "actions=1"));
            assertTrue(data.contains(key));
            Files.writeString(path, data.replace(key, key + guard)
                .replace(writer + "actions=1", writer + "actions=2")
                + "\n" + writer + "action.2.type=SET_FLAG\n"
                + writer + "action.2.flag=trial_ready\n" + writer + "action.2.value=true\n");
        }
        return StoryContentBundle.load(pack);
    }

    private static Playthrough start(StoryContentBundle bundle) throws Exception {
        var p = new Playthrough(bundle);
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("patient_area", "patient_scene");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("inn_door", "M02", "player");
        p.talkActor("innkeeper", "night_scene");
        p.flag("night_scene_done");
        assertFalse(p.game.runtime().progress().flag("interview_discussed"));
        p.interactActor("xuyan");
        p.expectEvent(SOURCE);
        return p;
    }

    private static void settled(Playthrough p, boolean sourceDone, boolean visitDone) {
        var r = p.game.runtime();
        assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
        assertTrue(p.game.canSave());
        assertNull(r.activeEvent());
        assertNull(r.dialogue());
        assertTrue(r.pendingEvents().isEmpty());
        assertEquals("player", r.cameraActor());
        assertFalse(r.locked("liuqinghe"));
        assertTrue(r.movement().positions().keySet().stream().noneMatch(r::locked));
        // In the inn the healer is a regular NPC until recruitment. In the pharmacy she was temporary.
        assertEquals(p.map().equals("M02") && !visitDone, r.movement().positions().containsKey("liuqinghe"));
        p.flag("interview_discussed");
        assertEquals(sourceDone, r.progress().completedOnce().contains(new EventKey("M02", SOURCE)));
        assertEquals(visitDone, r.progress().completedOnce().contains(new EventKey("M03", VISIT)));
        for (String flag : COMMIT) {
            assertEquals(visitDone, r.progress().flag(flag), flag);
        }
        assertEquals(visitDone ? List.of("char_a", "char_b") : List.of("char_a"),
            p.game.party().stream().map(member -> member.growth().id()).toList());
        assertTrue(p.game.objective().contains(visitDone ? "旧仓房" : "药铺"), p.game::objective);
        for (String flag : List.of("pharmacy_investigated", "dock_investigated", "warehouse_resolved",
            "paper_kite_requested", "q02_started", "q03_started")) {
            assertFalse(r.progress().flag(flag), flag);
        }
        assertFalse(r.progress().completedOnce().contains(new EventKey("M03", "pharmacy_evidence_before")));
    }

    private static void drainScene(Playthrough p, boolean published) {
        var seen = new boolean[2];
        p.drain(r -> {
            assertFalse(p.game.canSave());
            for (String flag : COMMIT) {
                assertFalse(r.progress().flag(flag), flag);
            }
            if (p.map().equals("M03")) {
                assertTrue(r.locked("player"));
                p.flag("interview_discussed");
                if (r.activeEvent() == null) {
                    assertEquals(List.of(VISIT), r.pendingEvents().stream().map(e -> e.eventId()).toList());
                    assertThrows(IllegalStateException.class, p.game::snapshot);
                    seen[0] = true;
                } else {
                    p.expectEvent(VISIT);
                    if (r.animationFrame("liuqinghe") != null) {
                        seen[1] = true;
                    }
                }
            }
        });
        assertEquals(published, seen[0], "pending continuation");
        assertEquals(published, seen[1], "temporary actor animation");
    }

    private static void terminal(List<Trace> history, String event, State state) {
        var ends = history.stream().filter(t -> t.eventId().equals(event))
            .filter(t -> t.state() == State.FAILED || t.state() == State.COMPLETED || t.state() == State.CANCELLED)
            .map(Trace::state).toList();
        assertEquals(List.of(state), ends, history::toString);
    }

    private static void failure(Playthrough p, Gate gate, long load) {
        var r = p.game.runtime();
        boolean before = gate == Gate.BEFORE;
        assertEquals(before ? "M02" : "M03", p.map());
        assertEquals(before, load == r.mapLoadId());
        if (!before) {
            terminal(r.previousHistory(), SOURCE, State.COMPLETED);
        }
        String event = before ? SOURCE : VISIT;
        terminal(r.history(), event, State.FAILED);
        var failures = r.history().stream().filter(t -> t.eventId().equals(event)
            && t.outcome() == Outcome.FAILED).toList();
        assertEquals(1, failures.size());
        var failed = failures.getFirst();
        assertEquals(before ? 41 : 20, failed.actionIndex() + 1);
        assertEquals(before ? "TRANSFER_MAP" : "COMMIT_FLAGS", failed.actionType());
        assertTrue(failed.detail().contains(before ? "Ineligible scene continuation: next_day_visit"
            : "Story transition guard rejected: trial_ready"), failed::detail);
        settled(p, !before, false);
    }

    private void finish(Playthrough p, String source, boolean originalDone) throws Exception {
        var r = p.game.runtime();
        p.assertSpawn("M03", "player");
        terminal(r.previousHistory(), source, State.COMPLETED);
        terminal(r.history(), VISIT, State.COMPLETED);
        assertEquals(1L, r.history().stream().filter(t -> t.eventId().equals(VISIT) && t.actionIndex() == 19
            && "COMMIT_FLAGS".equals(t.actionType()) && t.outcome() == Outcome.SUCCESS).count());
        settled(p, originalDone, true);
        p.roundTrip(root.resolve("recovered.sav"));
        settled(p, originalDone, true);
        var completed = p.game.runtime().progress().completedOnce();
        p.talkActor("child_family", "npc_child_family_treated");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("inn_door", "M02", "player");
        p.talkActor("xuyan", "npc_xuyan_investigation");
        p.door("exit_to_m01", "M01", "from_inn");
        p.door("pharmacy_door", "M03", "player");
        assertEquals(completed, p.game.runtime().progress().completedOnce());
        settled(p, originalDone, true);
        p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
        p.flag("pharmacy_investigated");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.enter("east_exit");
        p.assertSpawn("M04", "player");
        p.door("warehouse_door", "M05", "player");
        p.enter("warehouse_battle");
        p.expectEvent("warehouse_battle_pharmacy");
        p.drain();
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        p.fight(true);
        p.drain();
        p.flag("warehouse_resolved");
        p.flag("copper_token_acquired");
        p.flag("compensation_held");
        assertEquals(List.of("char_a", "char_b"), p.game.party().stream().map(c -> c.growth().id()).toList());
    }

    @Test void unmodifiedExternalChapterCommitsBothEvents() throws Exception {
        var p = start(bundle(Gate.NONE));
        drainScene(p, true);
        finish(p, SOURCE, true);
        System.out.println("F26 control sourceOnce=true visitOnce=true warehouse=pharmacy");
    }

    private void recover(Gate gate, boolean reload) throws Exception {
        boolean before = gate == Gate.BEFORE;
        var p = start(bundle(gate));
        long load = p.game.runtime().mapLoadId();
        drainScene(p, !before);
        failure(p, gate, load);
        if (reload) {
            p.roundTrip(root.resolve("interrupted.sav"));
            assertEquals(before ? "M02" : "M03", p.map());
            settled(p, !before, false);
        }
        assertFalse(p.game.runtime().progress().flag("trial_ready"));
        if (before) {
            p.talkActor("innkeeper", "npc_innkeeper_after_rescue");
        } else {
            // Actually try the evidence counter before unlocking investigation.
            p.interactRegion("pharmacy_counter");
            p.drain();
            terminal(p.game.runtime().history(), "pharmacy_evidence_before", State.CANCELLED);
            p.talkActor("fever_child", "npc_fever_child_treated");
        }
        p.flag("trial_ready");
        settled(p, !before, false);
        long retryLoad = p.game.runtime().mapLoadId();
        String retry = before ? "xuyan_interview_retry" : "next_day_visit_retry";
        p.interactActor(before ? "xuyan" : "child_family");
        if (before) {
            p.expectEvent(retry);
        }
        drainScene(p, true);
        assertNotEquals(retryLoad, p.game.runtime().mapLoadId());
        finish(p, retry, !before);
        System.out.println("F26 " + gate + " reload=" + reload + " retry=" + retry
            + " sourceOnce=" + !before + " visitOnce=true warehouse=pharmacy");
    }

    @Test void innRetryInSameSession() throws Exception {
        recover(Gate.BEFORE, false);
    }

    @Test void innRetryAfterDiskRestore() throws Exception {
        recover(Gate.BEFORE, true);
    }

    @Test void familyRetryInSameSession() throws Exception {
        recover(Gate.AFTER, false);
    }

    @Test void familyRetryAfterDiskRestore() throws Exception {
        recover(Gate.AFTER, true);
    }

    private static final String OPENING = """
        door pharmacy_door M03 player
        region patient_area patient_scene
        drain
        door exit_to_m01 M01 from_pharmacy
        door inn_door M02 player
        talk innkeeper night_scene
        drain
        """;

    @Test void replayChecksBothRecoveryLocationsAndDiskBoundaries() throws Exception {
        for (Gate gate : List.of(Gate.BEFORE, Gate.AFTER)) {
            boolean before = gate == Gate.BEFORE;
            String failure = before ? "talk xuyan xuyan_interview\ndrain\nmap M02\n"
                : "sceneTalk xuyan xuyan_interview M03 next_day_visit FAILED\nmap M03\n";
            String retry = before ? """
                talk innkeeper npc_innkeeper_after_rescue
                drain
                sceneTalk xuyan xuyan_interview_retry M03 next_day_visit COMPLETED
                """ : """
                talk fever_child npc_fever_child_treated
                drain
                sceneTalk child_family next_day_visit_retry M03 next_day_visit COMPLETED
                """;
            String travel = before ? "door exit_to_m01 M01 from_inn\n" : "door exit_to_m01 M01 from_pharmacy\n";
            travel += "enter east_exit east_exit_locked\ndrain\nmap M01\n";
            travel += before ? "door inn_door M02 player\n" : "door pharmacy_door M03 player\n";
            String route = OPENING + failure + """
                saveReload
                flag interview_discussed true
                flag child_revisited false
                flag xuyan_interviewed false
                flag healer_joined false
                flag investigation_open false
                party char_b false
                """ + travel + retry + """
                complete next_day_visit
                saveReload
                map M03
                flag child_revisited true
                flag xuyan_interviewed true
                flag healer_joined true
                flag investigation_open true
                flag pharmacy_investigated false
                actor liuqinghe false
                party char_b true
                region pharmacy_counter pharmacy_evidence_before
                drain
                flag pharmacy_investigated true
                """;
            StoryReplay.run("recovery-" + gate, route.lines().toList(), root, bundle(gate));
        }
    }

    @Test void replayRejectsWrongTerminalAndWrongContinuation() throws Exception {
        var bundle = bundle(Gate.NONE);
        for (String expected : List.of("next_day_visit FAILED", "unknown COMPLETED")) {
            var script = OPENING + "sceneTalk xuyan xuyan_interview M03 " + expected;
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("wrong", script.lines().toList(), root, bundle));
            assertTrue(error.getMessage().contains("wrong:8 [M03] sceneTalk"), error::getMessage);
            assertTrue(error.getMessage().contains("Missing " + (expected.endsWith("FAILED")
                ? "FAILED for next_day_visit" : "continuation unknown")), error::getMessage);
        }
    }
}
