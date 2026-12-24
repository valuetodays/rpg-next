package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DebugRoomStationsTest {
    @Test void allNineAuthoredStationsHaveDistinctSingleTileLabelsAndReachableApproaches() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            assertEquals(Set.of("probe", "gain_money", "spend_money", "gain_item", "take_item",
                "chest", "batch_receipts", "shop", "battle"), run.stations().keySet());
            var map = run.session().runtime().map();
            assertEquals(20, map.collision().grid().columns());
            assertEquals(10, map.collision().grid().rows());
            assertEquals(9, run.stations().values().stream().map(IsolatedStoryRun.Station::label).distinct().count());
            for (var entry : run.stations().entrySet()) {
                TilePosition tile = entry.getValue().tile();
                assertEquals(Set.of(tile), map.regions().get(entry.getKey()).tiles());
                assertFalse(map.collision().isWalkable(tile), "A counter cannot be stood on");
                approach(run.session(), entry.getKey());
                assertTrue(run.session().canSave());
            }
        }
    }

    @Test void sustainedMovementFromAisleStopsAtBothRowsAndRealEStillTriggers() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            var normalSpeed = game.runtime().movement().config();
            game.runtime().setConfig(new MovementConfig(.01));
            step(game, Direction.UP); // (2,3), lower aisle
            for (int x = 2; x < 6; x++) {
                step(game, Direction.RIGHT);
            }
            game.runtime().setConfig(normalSpeed);
            // Hold the direction as a real player would; cannot step on the gain-money target.
            holdToward(game, Direction.DOWN);
            assertEquals(new TilePosition(6, 2), player(game));
            assertEquals(Direction.DOWN, game.runtime().facing("player"));
            assertTrue(game.canSave());
            game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
            assertEquals(5, game.silver());
            receipts(game, ResourceFeedback.money(5));
            // Upper aisle: hold into the multi-loot counter, then release and press E.
            game.runtime().setConfig(new MovementConfig(.01));
            for (int y = 2; y < 5; y++) {
                step(game, Direction.UP);
            }
            game.runtime().setConfig(normalSpeed);
            holdToward(game, Direction.UP);
            assertEquals(new TilePosition(6, 6), player(game));
            assertEquals(Direction.UP, game.runtime().facing("player"));
            assertTrue(game.canSave());
            game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
            assertEquals(10, game.silver());
            assertEquals(3, game.bag().count("herb"));
            assertEquals(2, game.bag().count("tonic"));
            receipts(game, ResourceFeedback.item("金疮药", 1),
                ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(5));
        }
    }

    @Test void moneyGainIsOnceSpendRepeatsAndInsufficientBalanceDoesNotEmitReceipt() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            trigger(game, "spend_money");
            assertEquals(0, game.silver());
            assertTrue(game.notice().contains("银两不足"));
            receipts(game);
            trigger(game, "gain_money");
            assertEquals(5, game.silver());
            receipts(game, ResourceFeedback.money(5));
            trigger(game, "gain_money");
            assertEquals(5, game.silver());
            receipts(game);
            for (long left : List.of(3L, 1L)) {
                trigger(game, "spend_money");
                assertEquals(left, game.silver());
                receipts(game, ResourceFeedback.money(-2));
            }
            trigger(game, "spend_money");
            assertEquals(1, game.silver());
            assertTrue(game.notice().contains("银两不足"));
            receipts(game);
            game = run.reset();
            assertEquals(0, game.silver());
            trigger(game, "gain_money");
            receipts(game, ResourceFeedback.money(5));
        }
    }

    @Test void itemGainIsOnceConsumptionRepeatsAndAbsentItemIsRejected() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            assertEquals(2, game.bag().count("herb"));
            trigger(game, "gain_item");
            assertEquals(3, game.bag().count("herb"));
            receipts(game, ResourceFeedback.item("金疮药", 1));
            trigger(game, "gain_item");
            assertEquals(3, game.bag().count("herb"));
            receipts(game);
            for (int left = 2; left >= 0; left--) {
                trigger(game, "take_item");
                assertEquals(left, game.bag().count("herb"));
                receipts(game, ResourceFeedback.item("金疮药", -1));
            }
            trigger(game, "take_item");
            assertEquals(0, game.bag().count("herb"));
            assertTrue(game.notice().contains("物品数量不足"));
            receipts(game);
            assertEquals(2, run.reset().bag().count("herb"));
        }
    }

    @Test void chestIsConsumedExactlyOnceSurvivesDiskSaveAndReturnsAfterReset() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            var key = new EventKey("DEBUG_ROOM", "chest");
            assertTrue(game.lootMarkers().stream().anyMatch(m -> m.id().equals("chest")));
            trigger(game, "chest");
            assertEquals(3, game.bag().count("herb"));
            receipts(game, ResourceFeedback.item("金疮药", 1));
            assertTrue(game.runtime().progress().completedOnce().contains(key));
            assertFalse(game.lootMarkers().stream().anyMatch(m -> m.id().equals("chest")));
            trigger(game, "chest");
            assertEquals(3, game.bag().count("herb"));
            receipts(game);
            var save = run.saveDirectory().resolve("manual.sav");
            SaveFile.write(save, game.snapshot());
            game.restore(SaveFile.read(save));
            trigger(game, "chest");
            assertEquals(3, game.bag().count("herb"));
            receipts(game);
            game = run.reset();
            assertFalse(game.runtime().progress().completedOnce().contains(key));
            assertTrue(game.lootMarkers().stream().anyMatch(m -> m.id().equals("chest")));
            trigger(game, "chest");
            receipts(game, ResourceFeedback.item("金疮药", 1));
        }
    }

    @Test void compoundLootProducesRealOrderedReceiptsForExistingPlaybackWithoutChangingTiming() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            trigger(game, "batch_receipts");
            assertEquals(3, game.bag().count("herb"));
            assertEquals(2, game.bag().count("tonic"));
            assertEquals(5, game.silver());
            var expected = List.of(ResourceFeedback.item("金疮药", 1),
                ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(5));
            var committed = game.drainResourceFeedback();
            assertEquals(expected, committed);
            var playback = new ResourceFeedbackPlayback();
            playback.advance(0, committed);
            for (var receipt : expected) {
                assertEquals(receipt, playback.current());
                playback.advance(ResourceFeedbackPlayback.DURATION_SECONDS, List.of());
            }
            assertNull(playback.current());
            trigger(game, "batch_receipts");
            receipts(game);
        }
    }

    @Test void shopOpensThroughERealBuySellAndFailureUseExistingPricesAndReceipts() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            trigger(game, "shop");
            assertEquals(GameSession.Mode.SHOP, game.mode());
            assertEquals("青溪药铺", game.shop().name());
            assertTrue(game.tradeOptions().contains(new GameSession.TradeOption("herb", true, 5)));
            assertTrue(game.tradeOptions().contains(new GameSession.TradeOption("herb", false, 2)));
            assertThrows(IllegalArgumentException.class, () -> game.trade("herb", true, 1));
            assertEquals(0, game.silver());
            assertEquals(2, game.bag().count("herb"));
            receipts(game);
            game.closeShop();
            trigger(game, "gain_money");
            receipts(game, ResourceFeedback.money(5));
            trigger(game, "shop");
            game.trade("herb", true, 1);
            assertEquals(0, game.silver());
            assertEquals(3, game.bag().count("herb"));
            receipts(game, ResourceFeedback.money(-5));
            game.trade("herb", false, 1);
            assertEquals(2, game.silver());
            assertEquals(2, game.bag().count("herb"));
            receipts(game, ResourceFeedback.money(2));
            assertThrows(IllegalArgumentException.class, () -> game.trade("herb", false, 3));
            assertEquals(2, game.silver());
            assertEquals(2, game.bag().count("herb"));
            receipts(game);
            game.closeShop();
            assertTrue(game.canSave());
            assertEquals(0, run.reset().silver());
        }
    }

    @Test void realBattleStationReturnsToMapWithAuthoredDialoguePending() throws Exception {
        var bundle = DebugRoomLauncher.content();
        var game = GameSession.forChapter(bundle.base(), bundle.chapter(), bound -> 0);
        game.newGame();
        trigger(game, "battle");
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        for (int i = 0; i < 20 && game.battle().result() == BattleEngine.Result.ONGOING; i++) {
            var battle = game.battle();
            game.resolveRound(List.of(battle.combatant("char_a").mp() >= 3
                ? BattleEngine.Command.skill("char_a", "bandit", "slash")
                : BattleEngine.Command.attack("char_a", "bandit")));
        }
        assertEquals(BattleEngine.Result.VICTORY, game.battle().result());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        game.update(0, RuntimeCoordinator.Input.NONE);
        assertNotNull(game.runtime().dialogue());
        assertTrue(game.runtime().dialogue().text().contains("确认看到这句对白"));
        assertFalse(game.canSave());
        game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(game.canSave());
        assertEquals(12, game.silver());
        assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", "battle")));
    }

    private static void receipts(GameSession game, ResourceFeedback... expected) {
        assertEquals(List.of(expected), game.drainResourceFeedback());
        assertTrue(game.drainResourceFeedback().isEmpty());
    }

    /** Real directional edges and E; never teleport, modify resources or invoke event internals. */
    private static void trigger(GameSession game, String station) {
        approach(game, station);
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        if (game.mode() == GameSession.Mode.EXPLORING && game.runtime().dialogue() == null) {
            for (int i = 0; i < 10 && !game.canSave(); i++) {
                game.update(.01, RuntimeCoordinator.Input.NONE);
            }
            assertTrue(game.canSave());
        }
    }

    private static void approach(GameSession game, String station) {
        assertTrue(game.canSave());
        game.runtime().setConfig(new MovementConfig(.01));
        var tile = game.runtime().map().regions().get(station).tiles().iterator().next();
        int lane = tile.y() == 1 ? 3 : 5;
        while (player(game).y() != lane) {
            step(game, player(game).y() < lane ? Direction.UP : Direction.DOWN);
        }
        while (player(game).x() != tile.x()) {
            step(game, player(game).x() < tile.x() ? Direction.RIGHT : Direction.LEFT);
        }
        Direction toward = tile.y() == 1 ? Direction.DOWN : Direction.UP;
        step(game, toward);
        var expected = player(game);
        holdToward(game, toward);
        assertEquals(expected, player(game), "Held input must stop at the solid test counter");
        assertEquals(toward, game.runtime().facing("player"));
        assertNull(game.runtime().movement().process("player"));
        assertTrue(game.canSave());
    }

    private static void holdToward(GameSession game, Direction direction) {
        game.update(.016, new RuntimeCoordinator.Input(direction, direction, false, false, List.of()));
        for (int i = 0; i < 120; i++) {
            game.update(.016, new RuntimeCoordinator.Input(null, direction, false, false, List.of()));
        }
        game.update(.016, RuntimeCoordinator.Input.NONE);
    }

    private static TilePosition player(GameSession game) {
        return game.runtime().movement().position("player");
    }

    private static void step(GameSession game, Direction direction) {
        var before = player(game);
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(.01, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
        game.update(.01, RuntimeCoordinator.Input.NONE);
        var expected = switch (direction) {
            case UP -> new TilePosition(before.x(), before.y() + 1);
            case DOWN -> new TilePosition(before.x(), before.y() - 1);
            case LEFT -> new TilePosition(before.x() - 1, before.y());
            case RIGHT -> new TilePosition(before.x() + 1, before.y());
        };
        assertEquals(expected, player(game));
        assertTrue(game.canSave());
    }
}
