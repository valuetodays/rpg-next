package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.InteractionTargets;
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
        p.approachInteractionTiles(Set.of(counter));
        assertEquals(counter, marker(p, "q02_confirm").readyTile());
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
        return markers.getFirst();
    }

    private static void interact(ChapterOnePlaythroughTest.Playthrough p, String event) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        p.expectEvent(event);
        assertTrue(p.game.eventInteractionTargets(Q02).isEmpty());
    }
}
