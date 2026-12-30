package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class EncounterScenarioTest {
    private static GameSession game() throws Exception {
        return game(false);
    }

    private static GameSession game(boolean ordinary) throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            if (ordinary) {
                String modified = source.replace("map.trail.event.ambush.repeat=ONCE",
                    "map.trail.event.ambush.repeat=ONCE_PER_MAP_LOAD");
                assertNotEquals(source, modified);
                source = modified;
            }
            var game = new GameSession(ContentLoader.load(new StringReader(source)), n -> 0);
            game.newGame();
            return game;
        }
    }

    private static final String PHASE = """
        encounter.ambush.phases=last
        encounter.ambush.phase.last.trigger=CLEAR
        encounter.ambush.phase.last.enemies=extra
        encounter.ambush.phase.last.enemy.extra.name=援兵
        encounter.ambush.phase.last.enemy.extra.hp=1
        encounter.ambush.phase.last.enemy.extra.mp=0
        encounter.ambush.phase.last.enemy.extra.attack=2
        encounter.ambush.phase.last.enemy.extra.defense=0
        encounter.ambush.phase.last.enemy.extra.speed=1
        encounter.ambush.phase.last.restoreHp=2
        encounter.ambush.phase.last.cleanse=TEMPORARY
        encounter.ambush.escapeChance=100
        """;

    private static GameSession staged(String extra) throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            var game = new GameSession(ContentLoader.load(new StringReader(source + "\n" + extra)), n -> 0);
            game.newGame();
            return game;
        }
    }

    private static void reachBoundary(GameSession game) {
        encounter(game);
        game.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        game.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        assertEquals(BattleEngine.Result.ONGOING, game.battle().result());
        assertEquals("last", game.battle().pendingTransition().phaseId());
        assertEquals(EventScheduler.Phase.BATTLE_WAIT, game.runtime().activeEvent().phase());
        assertFalse(game.canSave());
        assertThrows(IllegalStateException.class, game::snapshot);
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        assertNull(game.reward());
        assertTrue(game.pendingDrops().isEmpty());
        assertEquals(0, game.experience());
        assertEquals(0, game.silver());
        assertFalse(game.runtime().progress().flag("ambush_won"));
    }

    @Test
    void oneMapEventAcrossTwoWavesAndSingleRewardAfterReload() throws Exception {
        var game = staged(PHASE);
        reachBoundary(game);
        int hp = game.battle().combatant("char_a").hp();
        int herbs = game.bag().count("herb");
        var token = game.battle().pendingTransition();
        game.confirmBattlePhase(token);
        assertThrows(IllegalStateException.class, () -> game.confirmBattlePhase(token));
        assertEquals(hp + 2, game.battle().combatant("char_a").hp());
        assertEquals("char_a", game.selection().actorId());
        assertNull(game.lastRound());
        game.resolveRound(List.of(BattleEngine.Command.attack("char_a", "extra")));
        assertEquals(new GameSession.Reward(20, 12), game.reward());
        game.acknowledgeBattle();
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        assertEquals(herbs + 1, game.bag().count("herb"));
        assertEquals(1, game.bag().count("coat"));
        input(game, 0, null, false, false);
        var save = game.snapshot();
        var loaded = staged(PHASE);
        loaded.restore(save);
        assertEquals(20, loaded.experience());
        assertEquals(12, loaded.silver());
        assertTrue(loaded.runtime().progress().flag("ambush_won"));
        assertTrue(loaded.markers().isEmpty());
        assertEquals(game.bag(), loaded.bag());
    }

    @Test
    void secondWaveEscapeCancelsEventAndPreBattleRestoreRestartsChain() throws Exception {
        var game = staged(PHASE);
        var start = game.snapshot();
        reachBoundary(game);
        var old = game.battle().pendingTransition();
        game.confirmBattlePhase(old);
        game.resolveRound(List.of(BattleEngine.Command.escape("char_a")));
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        assertFalse(game.runtime().progress().flag("ambush_won"));
        assertEquals(0, game.silver());
        assertEquals(0, game.experience());
        game.restore(start);
        assertTrue(game.runtime().suppressingArrows());
        game.update(0, RuntimeCoordinator.Input.NONE);
        assertFalse(game.runtime().suppressingArrows());
        reachBoundary(game);
        assertThrows(IllegalStateException.class, () -> game.confirmBattlePhase(old));
    }

    @Test
    void secondWaveDefeatReturnsToTitleAndRetryHasNoReward() throws Exception {
        var game = staged(PHASE.replace("attack=2", "attack=200"));
        var before = game.snapshot();
        reachBoundary(game);
        game.confirmBattlePhase(game.battle().pendingTransition());
        game.resolveRound(List.of(BattleEngine.Command.waitTurn("char_a")));
        assertEquals(BattleEngine.Result.DEFEAT, game.battle().result());
        assertNull(game.reward());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, game.mode());
        game.restore(before);
        assertTrue(game.runtime().suppressingArrows());
        game.update(0, RuntimeCoordinator.Input.NONE);
        assertFalse(game.runtime().suppressingArrows());
        assertEquals(before.bag(), game.bag());
        reachBoundary(game);
    }

    @Test
    void externalPhaseRejectsBadTriggerRecoveryAndRewards() {
        for (String invalid : List.of(PHASE.replace("CLEAR", "BAD"), PHASE.replace("restoreHp=2", "restoreHp=-1"),
            PHASE.replace("TEMPORARY", "INVALID"), PHASE.replace("phases=last", "phases=last,last"),
            PHASE + "encounter.ambush.phase.last.silver=1\n")) {
            assertThrows(IllegalArgumentException.class, () -> staged(invalid));
        }
    }

    private static void input(GameSession g, double elapsed, Direction d, boolean interact, boolean confirm) {
        g.update(elapsed, new RuntimeCoordinator.Input(d, null, interact, confirm, List.of()));
    }
    private static void step(GameSession g, Direction d) { input(g, .2, d, false, false); }
    private static void talk(GameSession g, int lines) {
        input(g, 0, null, true, false);
        for (int i = 0; i < lines; i++) {
            input(g, 0, null, false, true);
        }
        input(g, 0, null, false, false);
    }

    private static void encounter(GameSession g) {
        step(g, RIGHT);
        talk(g, 3);
        step(g, UP);
        for (int i = 0; i < 4; i++) {
            step(g, RIGHT);
        }
        step(g, DOWN);
        input(g, 0, null, false, false);
        assertEquals("trail", g.runtime().map().id());
        assertTrue(g.markers().isEmpty());
        step(g, RIGHT);
        talk(g, 2);
        assertEquals(1, g.markers().size());
        step(g, UP);
        step(g, RIGHT);
        step(g, RIGHT);
        g.update(2, new RuntimeCoordinator.Input(RIGHT, RIGHT, false, false, List.of()));
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        assertEquals(new TilePosition(5, 3), g.runtime().movement().position("player"));
        assertEquals(EventScheduler.Phase.BATTLE_WAIT, g.runtime().activeEvent().phase());
    }

    @Test void explorationBattleVictoryRewardsAndPermanentEncounterRemoval() throws Exception {
        var g = game();
        encounter(g);
        assertEquals(0, g.experience());
        assertFalse(g.runtime().progress().flag("ambush_won"));
        g.update(10, new RuntimeCoordinator.Input(RIGHT, RIGHT, true, true, List.of()));
        assertEquals(new TilePosition(5, 3), g.runtime().movement().position("player"));
        assertEquals(0, g.battle().round());
        g.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        assertEquals(BattleEngine.Result.ONGOING, g.battle().result());
        g.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        assertEquals(BattleEngine.Result.VICTORY, g.battle().result());
        assertEquals(new GameSession.Reward(20, 12), g.reward());
        assertEquals(0, g.silver());
        g.acknowledgeBattle();
        assertEquals(GameSession.Mode.EXPLORING, g.mode());
        assertEquals(20, g.experience());
        assertEquals(12, g.silver());
        assertEquals(43, g.hero().hp());
        assertEquals(9, g.hero().mp());
        assertEquals(2, g.heroState().level());
        assertEquals(54, g.hero().definition().maxHp());
        assertEquals(List.of("slash", "wind"), g.hero().skills().stream().map(k -> k.id()).toList());
        assertTrue(g.runtime().progress().flag("ambush_won"));
        assertTrue(g.markers().isEmpty());
        assertFalse(g.runtime().locked("player"));
        assertThrows(IllegalStateException.class, g::acknowledgeBattle);
        input(g, 0, null, false, false);
        step(g, LEFT);
        step(g, RIGHT);
        assertEquals(GameSession.Mode.EXPLORING, g.mode());
        assertEquals(12, g.silver());
        g.newGame();
        assertEquals(0, g.experience());
        assertEquals(48, g.hero().hp());
        assertEquals(1, g.heroState().level());
        assertFalse(g.runtime().progress().flag("ambush_won"));
    }

    private static void win(GameSession g) {
        g.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        g.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        assertEquals(BattleEngine.Result.VICTORY, g.battle().result());
        g.acknowledgeBattle();
    }

    private static void reloadTrail(GameSession g) {
        input(g, 0, null, false, false);
        // From encounter (5,3), walk around the watcher at (3,2).
        for (int i = 0; i < 4; i++) {
            step(g, LEFT);
        }
        step(g, DOWN);
        assertEquals("village", g.runtime().map().id());
        input(g, 0, null, false, false);
        step(g, RIGHT);
        assertEquals("trail", g.runtime().map().id());
        input(g, 0, null, false, false);
    }

    @Test void storyEncounterStaysGoneAfterMapReload() throws Exception {
        var g = game();
        encounter(g);
        win(g);
        long oldLoad = g.runtime().mapLoadId();
        reloadTrail(g);
        assertNotEquals(oldLoad, g.runtime().mapLoadId());
        assertTrue(g.markers().isEmpty());
        assertEquals(43, g.hero().hp());
        assertEquals(9, g.hero().mp());
        assertEquals(20, g.experience());
        assertEquals(12, g.silver());
    }

    @Test void ordinaryEncounterRespawnsOnReloadAndRetainsHeroState() throws Exception {
        var g = game(true);
        encounter(g);
        win(g);
        assertTrue(g.markers().isEmpty());
        reloadTrail(g);
        assertEquals(1, g.markers().size());
        step(g, UP);
        step(g, RIGHT);
        step(g, RIGHT);
        step(g, RIGHT);
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        assertEquals(43, g.battle().combatant("char_a").hp());
        assertEquals(9, g.battle().combatant("char_a").mp());
        assertEquals(23, g.battle().combatant("bandit").hp());
        win(g);
        assertEquals(38, g.hero().hp());
        assertEquals(6, g.hero().mp());
        assertEquals(40, g.experience());
        assertEquals(24, g.silver());
    }

    @Test void battleMedicineConsumptionPersistsThroughVictoryAndDrop() throws Exception {
        var g = game();
        encounter(g);
        g.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        assertEquals(43, g.battle().combatant("char_a").hp());
        g.resolveRound(List.of(BattleEngine.Command.item("char_a", "char_a", "herb")));
        assertEquals(1, g.bag().count("herb"));
        assertEquals(43, g.battle().combatant("char_a").hp());
        g.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        g.acknowledgeBattle();
        assertEquals(2, g.bag().count("herb")); // one used and one dropped
        assertEquals(43, g.hero().hp());
        assertEquals(20, g.experience());
    }

    @Test void defeatAbandonsGameWithoutVictoryFlagOrReward() throws Exception {
        var g = game();
        encounter(g);
        var old = g.runtime();
        for (int i = 0; i < 20 && g.battle().result() == BattleEngine.Result.ONGOING; i++) {
            g.resolveRound(List.of(BattleEngine.Command.waitTurn("char_a")));
        }
        assertEquals(BattleEngine.Result.DEFEAT, g.battle().result());
        assertNull(g.reward());
        g.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, g.mode());
        assertNull(g.runtime());
        assertFalse(old.progress().flag("ambush_won"));
        assertFalse(old.locked("player"));
        assertEquals(0, g.experience());
        assertEquals(0, g.silver());
    }
}
