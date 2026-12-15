package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class PrologueScenarioTest {
    private static String content() throws Exception {
        try (var stream = PrologueScenarioTest.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private static ContentPack pack() throws Exception {
        return ContentLoader.load(new StringReader(content()));
    }

    private static void step(RuntimeCoordinator r, Direction direction) {
        r.advanceFrame(.2, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
    }

    private static void interact(RuntimeCoordinator r) {
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    private static void confirm(RuntimeCoordinator r) {
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
    }

    private static void release(RuntimeCoordinator r) {
        r.advanceFrame(0, RuntimeCoordinator.Input.NONE);
    }

    private static void walkToGate(RuntimeCoordinator r) {
        step(r, UP);
        for (int i = 0; i < 4; i++) {
            step(r, RIGHT);
        }
        step(r, DOWN);
    }

    @Test void realContentNewGameDialogueUnlockTransferAndNextStory() throws Exception {
        var pack = pack();
        var game = new GameSession(pack);
        assertEquals(GameSession.Mode.TITLE, game.mode());
        game.newGame();
        var r = game.runtime();
        assertEquals("目标：请先与村长对话。", game.objective());
        assertEquals("village", r.map().id());
        assertEquals(new TilePosition(2, 2), r.movement().position("player"));
        step(r, RIGHT);
        interact(r);
        assertNotNull(r.dialogue());
        assertEquals("村长", r.dialogue().speaker());
        assertTrue(r.locked("player"));
        assertFalse(r.progress().flag("briefed"));
        confirm(r);
        assertEquals("沈舟", r.dialogue().speaker());
        confirm(r);
        assertEquals("村长", r.dialogue().speaker());
        confirm(r);
        assertNull(r.dialogue());
        assertNull(r.activeEvent());
        assertTrue(r.progress().flag("briefed"));
        assertEquals("目标：前往东边村口，进入山道。", game.objective());
        assertFalse(r.locked("player"));
        release(r);
        interact(r);
        assertNull(r.dialogue());
        walkToGate(r);
        assertEquals("trail", r.map().id());
        assertEquals("目标：与山道行人交谈，寻找送药队伍的消息。", game.objective());
        assertEquals(new TilePosition(2, 2), r.movement().position("player"));
        assertTrue(r.progress().flag("briefed"));
        assertNull(r.dialogue());
        release(r);
        step(r, RIGHT);
        interact(r);
        assertEquals("山道行人", r.dialogue().speaker());
        confirm(r);
        assertEquals("沈舟", r.dialogue().speaker());
        confirm(r);
        assertTrue(r.progress().flag("prologue_complete"));
        assertNull(r.dialogue());
        release(r);
        step(r, LEFT);
        assertEquals("village", r.map().id());
        assertEquals(new TilePosition(5, 2), r.movement().position("player"));
        assertTrue(r.progress().flag("prologue_complete"));
        assertEquals(2, r.progress().completedOnce().size());
        assertEquals("目标：击退山道上的拦路人。", game.objective());
        game.newGame();
        assertEquals("目标：请先与村长对话。", game.objective());
        assertTrue(game.runtime().progress().flags().isEmpty());
    }

    @Test void gateBeforeBriefingRemainsInVillage() throws Exception {
        var pack = pack();
        var r = new RuntimeCoordinator(pack.catalog(), pack.initialMap());
        walkToGate(r);
        assertEquals("village", r.map().id());
        assertEquals("gate_closed", r.activeEvent().eventId());
        assertNotNull(r.dialogue());
        confirm(r);
        assertNull(r.dialogue());
        assertFalse(r.progress().flag("briefed"));
        assertEquals("village", r.map().id());
        assertTrue(r.history().stream().anyMatch(t -> t.eventId().equals("gate_open")
            && t.state() == EventScheduler.State.CANCELLED));
    }

    @Test void rejectsUnknownDuplicateMissingAndBrokenReferences() throws Exception {
        String source = content();
        var invalidCases = List.of(
            source + "\nformat=1\n",
            source + "\nunknown=1\n",
            source.replace("format=1", "format=2"),
            source.replace("map.village.spawn=2,2", "map.village.spawn=0,0"),
            source.replace("triggers=ACTOR:elder", "triggers=ACTOR:missing"),
            source.replace("action.1.map=trail", "action.1.map=unknown"),
            source.replace("action.4.value=true", "action.4.value=maybe"),
            source.replace("map.village.event.briefing.action.1.speaker=村长\n", ""),
            source.replace("objective.trail.map=trail", "objective.trail.map=unknown"),
            source.replace("objective.complete.conditions=FLAG_TRUE:prologue_complete", "objective.complete.conditions=FLAG_TRUE:unknown"),
            source.replace("objective.start.conditions=\n", "objective.start.conditions=FLAG_TRUE:briefed\n"),
            source.replace("objectives=finished,ending,boss_back,boss,cellar_clear,cellar_clue,cellar,court_clear,court,side_won,side_started,side_intro,road_clear,group_ready,one_joined,recruit,victory,complete,trail,travel,start",
                "objectives=start,finished,ending,boss_back,boss,cellar_clear,cellar_clue,cellar,court_clear,court,side_won,side_started,side_intro,road_clear,group_ready,one_joined,recruit,victory,complete,trail,travel"),
            source.replace("action.1.price=0", "action.1.price=-1"),
            source.replace("ending.flag=story_finished", "ending.flag=unknown"),
            source.replace("action.1.encounter=ambush", "action.1.encounter=missing"),
            source + "\nmalformed line\n"
        );
        for (int i = 0; i < invalidCases.size(); i++) {
            String invalid = invalidCases.get(i);
            assertNotEquals(source, invalid, "Mutation must change input: " + i);
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(invalid)),
                "Invalid content case " + i);
        }
    }
}
