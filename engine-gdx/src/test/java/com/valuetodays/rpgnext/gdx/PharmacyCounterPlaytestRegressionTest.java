package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.TriggerFact;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Issue #76: do not navigate by the invisible q02_counter region when testing the player's reported approach. */
class PharmacyCounterPlaytestRegressionTest {
    @TempDir Path directory;

    @Test void leftSideFloorApproachWithoutOptionalMainInquiry() throws Exception {
        play(false, false);
    }

    @Test void leftCounterEdgeWithoutOptionalMainInquiry() throws Exception {
        play(false, true);
    }

    @Test void leftCounterEdgeAfterOptionalMainInquiry() throws Exception {
        play(true, true);
    }

    private void play(boolean mainFirst, boolean edge) throws Exception {
        play(mainFirst, edge, false);
    }

    @Test void confirmOnClearedFloorThenDeliverFromAisle() throws Exception {
        play(true, true, true);
    }

    @Test void confirmFromAisleThenDeliverOnClearedFloor() throws Exception {
        play(false, false, true);
    }

    private void play(boolean mainFirst, boolean edge, boolean cleared) throws Exception {
        var p = cleared
            ? new ChapterOnePlaythroughTest.Playthrough(InteriorDoorCandidateTest.candidate(directory.resolve("pack")))
            : new ChapterOnePlaythroughTest.Playthrough();
        p.openInvestigation();
        if (mainFirst) {
            p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
        }
        assertEquals(mainFirst, p.game.runtime().progress().flag("pharmacy_investigated"));
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        // Even with a pending side quest, the separate central shop remains usable.
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("pharmacy_door", "M03", "player");
        leftCounter(p, cleared, edge, "q02_confirm", mainFirst);
        p.drain();
        p.flag("q02_confirmed");
        assertEquals(mainFirst, p.game.runtime().progress().flag("pharmacy_investigated"));
        if (!mainFirst) {
            p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
            p.flag("pharmacy_investigated");
        }
        p.repeatDialogue("q02_customer_inside", "npc_q02_customer_inside_default", "等着");
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        p.door("east_exit", "M04", "player");
        p.talkRegion("q02_herb", "q02_collect");
        p.door("west_exit", "M01", "from_m04");
        p.door("pharmacy_door", "M03", "player");
        leftCounter(p, cleared, !edge, "q02_deliver", true);
        p.drain();
        p.flag("q02_delivered");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_thanks");
        assertEquals(TaskState.COMPLETE, p.game.storyTasks().stream()
            .filter(task -> task.id().equals("q02")).findFirst().orElseThrow().state());
        p.roundTrip(directory.resolve("complete-" + mainFirst + "-" + edge + ".sav"));
        p.flag("q02_thanked");
    }

    private void leftCounter(ChapterOnePlaythroughTest.Playthrough p, boolean cleared, boolean edge, String event,
                             boolean investigated) throws Exception {
        assertEquals(new TilePosition(8, 2), p.player());
        for (int i = 0; i < 3; i++) {
            step(p, Direction.RIGHT);
        }
        for (int i = 0; i < (edge ? 6 : 5); i++) {
            step(p, Direction.UP);
        }
        if (edge) {
            // B2 opens (12,8). Face the retained counter one tile farther north.
            step(p, Direction.RIGHT);
            if (cleared) {
                step(p, Direction.UP);
            }
        }
        TilePosition origin = edge ? new TilePosition(cleared ? 12 : 11, 8) : new TilePosition(11, 7);
        TilePosition target = edge ? new TilePosition(12, cleared ? 9 : 8) : new TilePosition(11, 8);
        Direction direction = edge && !cleared ? Direction.RIGHT : Direction.UP;
        assertEquals(origin, p.player());
        assertEquals(direction, p.game.runtime().facing("player"));
        assertTrue(p.game.isActiveIdentity("char_a"));
        assertTrue(p.game.isActiveIdentity("char_b"));
        p.flag("investigation_open");
        p.flag("q02_started");
        p.flag("q02_customer_waiting_inside");
        assertEquals(investigated, p.game.runtime().progress().flag("pharmacy_investigated"));
        p.roundTrip(directory.resolve("before-" + event + ".sav"));
        assertEquals(origin, p.player());
        assertEquals(direction, p.game.runtime().facing("player"));
        var r = p.game.runtime();
        var fact = new TriggerFact.Interaction(0, "player", origin, target, r.movement().occupantAt(target));
        var candidates = EventMatcher.candidates(r.map(), fact);
        var resources = new EventMatcher.Resources(p.game.silver(), Map.of(), Set.of("char_a", "char_b"));
        var eligibility = candidates.stream().map(candidate -> candidate.id() + "="
            + EventMatcher.conditionsHold(r.map(), candidate, "player", r.movement().positions(),
                r.progress().flags(), resources)).toList();
        String detail = "E origin=" + origin + " facing=" + direction + " target=" + target
            + " party=char_a,char_b flags=" + r.progress().flags() + " candidates=" + eligibility;
        System.out.println(detail);
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertNotNull(p.game.runtime().activeEvent(), detail);
        assertEquals(event, p.game.runtime().activeEvent().eventId(), detail);
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M03", event)));
    }

    private static void step(ChapterOnePlaythroughTest.Playthrough p, Direction direction) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(.01, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
        assertEquals("M03", p.map());
        assertTrue(p.game.canSave());
    }
}
