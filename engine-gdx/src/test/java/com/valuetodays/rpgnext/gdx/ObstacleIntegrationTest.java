package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.GameProgress;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ObstacleIntegrationTest {
    @TempDir Path root;
    private static final TilePosition GATE = new TilePosition(10, 17);
    private static final GameProgress.EventKey CONTROL = new GameProgress.EventKey("M01", "trial_gate");

    private static void step(Playthrough p, Direction direction) {
        p.update(0, Input.NONE);
        p.update(.01, new Input(direction, null, false, false, List.of()));
    }

    @Test void realMovementDetoursThenCrossesAndReloadsOnOpenTileWithoutPublishingInvalidSave() throws Exception {
        var p = new Playthrough(ObstacleStoryTest.fixture(false, false));
        var start = p.player();
        step(p, Direction.RIGHT);
        assertEquals(start, p.player());
        assertTrue(p.game.runtime().movement().reservations().isEmpty());
        p.interactActor("zhou");
        p.expectEvent("trial_gate");
        p.update(0, new Input(null, null, false, false, List.of(), true));
        p.drain();
        assertFalse(p.game.snapshot().world().completedOnce().contains(CONTROL));
        assertFalse(p.game.runtime().movement().isWalkable(GATE));
        p.talkActor("zhou", "trial_gate");
        assertTrue(p.game.snapshot().world().completedOnce().contains(CONTROL));
        p.approachInteractionTiles(Set.of(GATE));
        step(p, p.game.runtime().facing("player"));
        assertEquals(GATE, p.player());
        p.roundTrip(root.resolve("standing.sav"));
        assertEquals(GATE, p.player());
        var good = p.game.snapshot();
        var world = good.world();
        var flags = new HashMap<>(world.flags());
        flags.put("trial_open", false);
        var closed = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(),
            flags, world.completedOnce(), world.completedPerLoad(), world.worldNpcs(), world.localRoutines(), world.variables());
        var bad = root.resolve("closed.sav");
        SaveFile.write(bad, new GameSave(closed, good.characters(), good.bag(), good.silver(), good.leaderScopes()));
        var decoded = SaveFile.read(bad);
        var active = p.game.runtime();
        assertThrows(IllegalArgumentException.class, () -> p.game.restore(decoded));
        assertSame(active, p.game.runtime());
        assertEquals(good, p.game.snapshot());
        p.door("inn_door", "M02", "player");
        p.roundTrip(root.resolve("away.sav"));
        p.door("exit_to_m01", "M01", "from_inn");
        assertTrue(p.game.runtime().movement().isWalkable(GATE));
        p.talkActor("zhou", "gate_report");
        p.game.newGame();
        assertFalse(p.game.runtime().movement().isWalkable(GATE));
        assertFalse(p.game.snapshot().world().completedOnce().contains(CONTROL));
    }

    @Test void pendingNpcStepSettlesBeforeCloseAndFailedOnceCanBeRetried() throws Exception {
        var p = new Playthrough(ObstacleStoryTest.fixture(true, true, "10,17;7,13"));
        p.approachActor("zhou");
        var r = p.game.runtime();
        var tile = new TilePosition(7, 13);
        assertEquals(new TilePosition(6, 13), r.movement().position("net_mender"));
        p.update(0, Input.NONE);
        p.update(0, npc(Direction.RIGHT));
        assertTrue(r.movement().reservations().containsKey(tile));
        p.update(0, new Input(null, null, true, false, List.of()));
        p.expectEvent("trial_gate");
        assertFalse(r.progress().flag("trial_open"));
        p.update(.01, Input.NONE);
        p.drain();
        assertEquals(tile, r.movement().position("net_mender"));
        var trace = StoryDiagnosis.latestAction(p.game, "trial_gate", "SET_OBSTACLE");
        assertNotNull(trace);
        assertEquals(EventScheduler.Outcome.FAILED, trace.outcome());
        assertTrue(trace.detail().contains("OCCUPIED"));
        assertTrue(r.movement().isWalkable(GATE));
        assertTrue(r.movement().isWalkable(tile));
        assertFalse(r.progress().completedOnce().contains(CONTROL));
        p.update(.01, npc(Direction.LEFT));
        assertEquals(new TilePosition(6, 13), r.movement().position("net_mender"));
        p.talkActor("zhou", "trial_gate");
        assertEquals(EventScheduler.Outcome.SUCCESS,
            StoryDiagnosis.latestAction(p.game, "trial_gate", "SET_OBSTACLE").outcome());
        assertTrue(r.progress().completedOnce().contains(CONTROL));
        assertFalse(r.movement().isWalkable(GATE));
        assertFalse(r.movement().isWalkable(tile));
        p.roundTrip(root.resolve("closed-after-retry.sav"));
        assertFalse(p.game.runtime().movement().isWalkable(tile));
    }

    private static Input npc(Direction direction) {
        return new Input(null, null, false, false,
            List.of(new RuntimeCoordinator.MoveInput("net_mender", direction)));
    }

    @Test void mapLoadClearsActionEvidenceButRetainsProjectedState() throws Exception {
        var bundle = ObstacleStoryTest.fixture(false, false);
        var steps = List.of("talk zhou trial_gate", "choose confirm", "drain", "obstacleResult trial_gate SUCCESS",
            "door inn_door M02 player", "obstacle M01 trial OPEN", "saveReload", "door exit_to_m01 M01 from_inn",
            "obstacle M01 trial OPEN", "obstacleResult trial_gate SUCCESS");
        var error = assertThrows(AssertionError.class, () -> StoryReplay.run("history", steps, root, bundle));
        assertTrue(error.getMessage().contains("history:10 [M01]"), error::getMessage);
        assertTrue(error.getMessage().contains("No obstacle action result"), error::getMessage);
    }
}
