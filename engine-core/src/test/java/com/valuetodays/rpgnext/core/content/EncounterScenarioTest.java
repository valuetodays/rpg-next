package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.UnaryOperator;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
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
        return staged(extra, UnaryOperator.identity());
    }

    private static GameSession staged(String extra, UnaryOperator<String> edit) throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            var game = new GameSession(ContentLoader.load(new StringReader(edit.apply(source) + "\n" + extra)), n -> 0);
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

    private static GameSession stocked(int herbs, int coats, long silver) throws Exception {
        var game = staged(PHASE, source -> source.replace("drops=herb:1;coat:1", "drops=herb:3;coat:3"));
        var initial = game.snapshot();
        var bag = initial.bag().add("herb", herbs - initial.bag().count("herb")).add("coat", coats);
        game.restore(new GameSave(initial.world(), initial.characters(), bag, silver, initial.leaderScopes()));
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.pause();
        game.equip("coat", "char_a");
        game.resume();
        return game;
    }

    private static void winTwoWaves(GameSession game) {
        encounter(game);
        game.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        game.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        assertNull(game.reward());
        assertTrue(game.pendingDrops().isEmpty());
        game.confirmBattlePhase(game.battle().pendingTransition());
        assertEquals(BattleEngine.Result.VICTORY,
            game.resolveRound(List.of(BattleEngine.Command.attack("char_a", "extra"))).result());
    }

    @Test
    void partialDropsCountEquippedGearAndSurviveDiskReload(@TempDir Path directory) throws Exception {
        var game = stocked(98, 97, 0);
        winTwoWaves(game);
        var before = game.bag();
        var preview = game.pendingDrops();
        assertEquals(Map.of("herb", 1, "coat", 2), preview);
        assertEquals(preview, game.pendingDrops());
        assertEquals(before, game.bag());
        game.acknowledgeBattle();
        assertEquals(99, game.bag().count("herb"));
        assertEquals(98, game.bag().count("coat"));
        game.update(0, RuntimeCoordinator.Input.NONE);
        var path = directory.resolve("after-waves.sav");
        SaveFile.write(path, game.snapshot());
        var loaded = stocked(2, 1, 0);
        loaded.restore(SaveFile.read(path));
        assertEquals(game.snapshot(), loaded.snapshot());
        loaded.pause();
        loaded.unequip("char_a", Slot.ARMOR);
        assertEquals(99, loaded.bag().count("coat"));
        assertEquals(20, loaded.experience());
        assertEquals(12, loaded.silver());
    }

    @Test
    void corruptedGearOwnershipCannotReplaceSettledSession() throws Exception {
        var game = stocked(98, 99, 0);
        winTwoWaves(game);
        game.acknowledgeBattle();
        game.update(0, RuntimeCoordinator.Input.NONE);
        var saved = game.snapshot();
        var corrupt = new GameSave(saved.world(), saved.characters(), saved.bag().add("coat", 1),
            saved.silver(), saved.leaderScopes());
        assertThrows(IllegalArgumentException.class, () -> game.restore(corrupt));
        assertEquals(saved, game.snapshot());
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
    }

    @Test
    void fullStacksStillAllowExperienceSilverAndOnceCompletion() throws Exception {
        var game = stocked(99, 99, GameSession.SILVER_LIMIT - 12);
        winTwoWaves(game);
        assertEquals(new GameSession.Reward(20, 12), game.reward());
        assertFalse(game.battleSilverLimited());
        assertTrue(game.pendingDrops().isEmpty());
        var bag = game.bag();
        game.acknowledgeBattle();
        assertEquals(bag, game.bag());
        assertEquals(GameSession.SILVER_LIMIT, game.silver());
        assertEquals(20, game.experience());
        assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("trail", "ambush")));
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
    }

    @Test
    void limitedSilverDoesNotBlockDropsExperienceOrOnce(@TempDir Path directory) throws Exception {
        assertEquals(9_999_999L, GameSession.SILVER_LIMIT);
        for (int room : List.of(0, 1, 11)) {
            var game = stocked(98, 97, GameSession.SILVER_LIMIT - room);
            winTwoWaves(game);
            assertEquals(new GameSession.Reward(20, room), game.reward());
            assertTrue(game.battleSilverLimited());
            assertEquals(GameSession.SILVER_LIMIT - room, game.silver());
            game.acknowledgeBattle();
            assertFalse(game.battleSilverLimited());
            assertEquals(GameSession.SILVER_LIMIT, game.silver());
            assertEquals(20, game.experience());
            assertEquals(99, game.bag().count("herb"));
            assertEquals(98, game.bag().count("coat"));
            assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("trail", "ambush")));
            assertThrows(IllegalStateException.class, game::acknowledgeBattle);
            game.update(0, RuntimeCoordinator.Input.NONE);
            var path = directory.resolve("cap-" + room + ".sav");
            SaveFile.write(path, game.snapshot());
            var copy = stocked(2, 1, 0);
            copy.restore(SaveFile.read(path));
            assertEquals(game.snapshot(), copy.snapshot());
        }
    }

    @Test
    void spentMedicineFreesOnlyOneDropSlotAcrossWaves() throws Exception {
        var game = stocked(99, 99, 0);
        encounter(game);
        game.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        game.resolveRound(List.of(BattleEngine.Command.item("char_a", "char_a", "herb")));
        assertEquals(98, game.bag().count("herb"));
        game.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        assertTrue(game.pendingDrops().isEmpty());
        game.confirmBattlePhase(game.battle().pendingTransition());
        assertEquals(98, game.bag().count("herb"));
        game.resolveRound(List.of(BattleEngine.Command.attack("char_a", "extra")));
        assertEquals(Map.of("herb", 1), game.pendingDrops());
        game.acknowledgeBattle();
        assertEquals(99, game.bag().count("herb"));
        assertEquals(98, game.bag().count("coat"));
    }

    @Test
    void rewardsPrecedeDialogueAndOnceWaitsForLastFlag() throws Exception {
        String prefix = "map.trail.event.ambush.";
        var game = staged(PHASE, source -> source.replace(prefix + "action.2.", prefix + "action.3.")
            .replace(prefix + "actions=2", prefix + "actions=3\n"
                + prefix + "action.2.type=SAY\n" + prefix + "action.2.speaker=山道行人\n"
                + prefix + "action.2.text=多谢相助。"));
        winTwoWaves(game);
        game.acknowledgeBattle();
        var key = new EventKey("trail", "ambush");
        assertEquals("多谢相助。", game.runtime().dialogue().text());
        assertEquals(20, game.experience());
        assertEquals(12, game.silver());
        assertEquals(3, game.bag().count("herb"));
        assertEquals(1, game.bag().count("coat"));
        assertFalse(game.canSave());
        assertTrue(game.markers().isEmpty());
        assertFalse(game.runtime().progress().completedOnce().contains(key));
        assertFalse(game.runtime().progress().flag("ambush_won"));
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        input(game, 0, null, false, true);
        input(game, 0, null, false, false);
        assertTrue(game.runtime().progress().flag("ambush_won"));
        assertTrue(game.runtime().progress().completedOnce().contains(key));
        assertTrue(game.canSave());
        assertEquals(12, game.silver());
        assertEquals(20, game.experience());
    }

    @Test
    void battleTailCannotBypassResourceActionRestrictions() {
        String prefix = "map.trail.event.ambush.action.2.";
        var error = assertThrows(IllegalArgumentException.class, () -> staged(PHASE,
            source -> source.replace(prefix + "type=SET_FLAG", prefix + "type=GAIN_MONEY")
                .replace(prefix + "flag=ambush_won", prefix + "amount=12")
                .replace(prefix + "value=true", "")));
        assertTrue(error.getMessage().contains("Resource change must be final"), error::getMessage);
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
