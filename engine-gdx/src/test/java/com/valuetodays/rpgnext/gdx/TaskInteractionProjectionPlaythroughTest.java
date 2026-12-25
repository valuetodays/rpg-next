package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.InteractionTargets;
import com.valuetodays.rpgnext.core.event.TaskInteractionMarkers;
import com.valuetodays.rpgnext.core.event.EventDefinition.TaskHint;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class TaskInteractionProjectionPlaythroughTest {
    private static final Set<String> Q02 = Set.of("q02_start", "q02_confirm", "q02_clue", "q02_collect",
        "q02_deliver", "q02_thanks");
    @TempDir Path directory;

    @Test void actualMedicineQuestTargetsFollowStageAndSurviveSaveRestore() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        p.openInvestigation();
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertFalse(marker(p, "q02_start").tiles().isEmpty());
        p.talkActor("q02_customer", "q02_start");
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        p.door("pharmacy_door", "M03", "player");
        var counter = new TilePosition(11, 8);
        assertTrue(marker(p, "q02_confirm").tiles().contains(counter));
        var anchor = task(p, "q02_confirm", TaskHint.SIDE).anchor();
        p.approachInteractionTiles(Set.of(counter));
        assertEquals(counter, marker(p, "q02_confirm").readyTile());
        assertEquals(anchor, task(p, "q02_confirm", TaskHint.SIDE).anchor());
        interact(p, "q02_confirm");
        p.drain();
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        marker(p, "q02_clue");
        p.talkActor("net_mender", "q02_clue");
        p.door("east_exit", "M04", "player");
        marker(p, "q02_collect");
        p.talkRegion("q02_herb", "q02_collect");
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        p.door("west_exit", "M01", "from_m04");
        p.door("pharmacy_door", "M03", "player");
        assertTrue(marker(p, "q02_deliver").tiles().contains(counter));
        p.approachInteractionTiles(Set.of(counter));
        var before = marker(p, "q02_deliver");
        assertEquals(counter, before.readyTile());
        p.roundTrip(directory.resolve("q02-target.sav"));
        assertEquals(before, marker(p, "q02_deliver"));
        var formalBefore = task(p, "q02_deliver", TaskHint.SIDE);
        p.game.pause();
        assertTrue(p.game.taskMarkers().isEmpty());
        p.game.resume();
        assertEquals(formalBefore, task(p, "q02_deliver", TaskHint.SIDE));
        interact(p, "q02_deliver");
        p.drain();
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        marker(p, "q02_thanks");
        p.talkActor("q02_customer", "q02_thanks");
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
    }

    private static InteractionTargets.Marker marker(ChapterOnePlaythroughTest.Playthrough p, String id) {
        var markers = p.game.eventInteractionTargets(Q02);
        assertEquals(List.of(id), markers.stream().map(InteractionTargets.Marker::eventId).toList());
        var formal = task(p, id, TaskHint.SIDE);
        assertTrue(markers.getFirst().tiles().contains(formal.anchor()));
        assertEquals(markers.getFirst().readyTile(), formal.readyTile());
        return markers.getFirst();
    }

    private static void interact(ChapterOnePlaythroughTest.Playthrough p, String event) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        p.expectEvent(event);
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
        assertTrue(p.game.taskMarkers().isEmpty());
    }

    @Test void mainInvestigationAndKiteHintsAreExplicitAndDisappearAfterTheirEvents() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertTrue(p.game.hasTaskHints());
        assertTrue(p.game.taskMarkers().isEmpty());
        p.openInvestigation(runtime -> assertTrue(p.game.taskMarkers().isEmpty()));
        task(p, "pharmacy_evidence_before", TaskHint.MAIN);
        assertTrue(p.game.shopMarkers().stream().noneMatch(shop ->
            shop.tiles().contains(task(p, "pharmacy_evidence_before", TaskHint.MAIN).anchor())));
        p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
        absent(p, "pharmacy_evidence_before");

        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertTrue(task(p, "kite_child_request", TaskHint.SIDE).actorAnchor());
        p.talkActor("kite_child", "kite_child_request");
        absent(p, "kite_child_request");
        p.door("east_exit", "M04", "player");
        task(p, "dock_evidence_before", TaskHint.MAIN);
        task(p, "kite_tree", TaskHint.SIDE);
        p.retrieveKite();
        absent(p, "kite_tree");
        p.door("west_exit", "M01", "from_m04");
        for (String id : List.of("kite_child_return", "aunt_kite")) {
            task(p, id, TaskHint.SIDE);
            p.talkActor("aunt", id);
            absent(p, id);
        }
        task(p, "zhou_medicine", TaskHint.SIDE);
        p.talkActor("zhou", "zhou_medicine");
        absent(p, "zhou_medicine");
        task(p, "aunt_medicine_report", TaskHint.SIDE);
        p.talkActor("aunt", "aunt_medicine_report");
        absent(p, "aunt_medicine_report");
        task(p, "kite_repair_pay", TaskHint.SIDE);
        p.talkActor("zhou", "kite_repair_pay");
        task(p, "kite_repair_tell", TaskHint.SIDE);
        p.talkActor("aunt", "kite_repair_tell");
        absent(p, "kite_repair_pay");
        absent(p, "kite_repair_tell");
    }

    @Test void familyLetterHintsFollowActualActorsAcrossMapChanges() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        absent(p, "q03_inquire");
        p.enterElderHome();
        assertTrue(task(p, "q03_start", TaskHint.SIDE).actorAnchor());
        p.talkActor("elder", "q03_start");
        absent(p, "q03_start");
        p.leaveElderHome();
        task(p, "q03_porter_clue", TaskHint.SIDE);
        p.talkActor("porter", "q03_porter_clue");
        absent(p, "q03_porter_clue");
        p.door("inn_door", "M02", "player");
        task(p, "q03_innkeeper_clue", TaskHint.SIDE);
        p.talkActor("innkeeper", "q03_innkeeper_clue");
        absent(p, "q03_innkeeper_clue");
        p.door("exit_to_m01", "M01", "from_inn");
        task(p, "q03_inquire", TaskHint.SIDE);
        p.talkActor("merchant", "q03_inquire");
        absent(p, "q03_inquire");
        task(p, "q03_accept", TaskHint.SIDE);
        p.talkActor("merchant", "q03_accept");
        absent(p, "q03_accept");
        var elder = task(p, "q03_deliver", TaskHint.SIDE);
        assertEquals(p.game.runtime().movement().position("elder"), elder.anchor());
        p.talkActor("elder", "q03_deliver");
        absent(p, "q03_deliver");
        p.enterElderHome();
        absent(p, "q03_start");
        absent(p, "q03_deliver");
        p.leaveElderHome();
        task(p, "q03_merchant_report", TaskHint.SIDE);
        p.talkActor("merchant", "q03_merchant_report");
        absent(p, "q03_merchant_report");
    }

    private static TaskInteractionMarkers.Marker task(ChapterOnePlaythroughTest.Playthrough p,
                                                       String id, TaskHint kind) {
        var matches = p.game.taskMarkers().stream().filter(marker -> marker.eventId().equals(id)).toList();
        assertEquals(1, matches.size(), id + " on current map");
        var marker = matches.getFirst();
        assertEquals(kind, marker.kind(), id);
        return marker;
    }

    private static void absent(ChapterOnePlaythroughTest.Playthrough p, String id) {
        assertTrue(p.game.taskMarkers().stream().noneMatch(marker -> marker.eventId().equals(id)), id);
    }
}
