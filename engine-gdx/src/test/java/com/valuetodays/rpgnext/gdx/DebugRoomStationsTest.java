package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.nio.file.Files;
import com.valuetodays.rpgnext.core.content.GameMessage;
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
    @Test void allEighteenAuthoredStationsHaveDistinctSingleTileLabelsAndReachableApproaches() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            assertEquals(Set.of("probe", "gain_money", "spend_money", "gain_item", "take_item",
                "chest", "batch_receipts", "shop", "battle", "gain_large", "balance_one", "equipment_shop",
                "choice_two", "choice_four", "party_setup", "battle_restricted", "battle_full", "dialogue_icons"), run.stations().keySet());
            var map = run.session().runtime().map();
            assertEquals(29, map.collision().grid().columns());
            assertEquals(new TilePosition(23, 1), run.stations().get("party_setup").tile());
            assertEquals(new TilePosition(23, 7), run.stations().get("battle_restricted").tile());
            assertEquals(new TilePosition(26, 7), run.stations().get("battle_full").tile());
            assertEquals(new TilePosition(26, 1), run.stations().get("dialogue_icons").tile());
            assertEquals(new TilePosition(20, 1), run.stations().get("choice_two").tile());
            assertEquals(new TilePosition(20, 7), run.stations().get("choice_four").tile());
            for (int i = 0; i < 6; i++) {
                assertEquals(new TilePosition(2 + 3 * i, 1), run.stations().get(
                    List.of("probe", "gain_money", "spend_money", "gain_large", "balance_one", "gain_item").get(i)).tile());
                assertEquals(new TilePosition(2 + 3 * i, 7), run.stations().get(
                    List.of("chest", "batch_receipts", "shop", "equipment_shop", "battle", "take_item").get(i)).tile());
            }
            assertEquals(10, map.collision().grid().rows());
            assertEquals(18, run.stations().values().stream().map(IsolatedStoryRun.Station::label).distinct().count());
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
            for (int x = 2; x < 5; x++) {
                step(game, Direction.RIGHT);
            }
            game.runtime().setConfig(normalSpeed);
            // Hold the direction as a real player would; cannot step on the gain-money target.
            holdToward(game, Direction.DOWN);
            assertEquals(new TilePosition(5, 2), player(game));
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
            assertEquals(new TilePosition(5, 6), player(game));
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

    @Test void authoredObjectsFollowRealOnceLifecycleAndDiskRestore() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            var initial = game.snapshot();
            assertEquals(Set.of("gain_item", "chest", "batch_receipts"), objectIds(game));
            for (var object : game.visibleMapObjects()) {
                assertEquals("DEBUG_ROOM", object.mapId());
                assertEquals(object.id(), object.eventId());
                assertEquals(run.stations().get(object.id()).tile(), object.tile());
                assertEquals(MapObjectCatalog.Collision.MAP, object.collision());
                assertFalse(game.runtime().map().collision().isWalkable(object.tile()));
            }
            assertEquals(MapObjectCatalog.Kind.OBJECT, object(game, "gain_item").kind());
            assertChest(game, "chest", false);
            assertChest(game, "batch_receipts", false);
            assertEquals(initial, game.snapshot());

            trigger(game, "gain_item");
            receipts(game, ResourceFeedback.item("金疮药", 1));
            assertEquals(Set.of("chest", "batch_receipts"), objectIds(game));
            trigger(game, "chest");
            receipts(game, ResourceFeedback.item("金疮药", 1));
            assertChest(game, "chest", true);
            assertChest(game, "batch_receipts", false);
            trigger(game, "batch_receipts");
            receipts(game, ResourceFeedback.item("金疮药", 1),
                ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(5));
            assertChest(game, "batch_receipts", true);
            assertEquals(5, game.bag().count("herb"));
            assertEquals(2, game.bag().count("tonic"));
            assertEquals(5, game.silver());

            var save = run.saveDirectory().resolve("manual.sav");
            SaveFile.write(save, game.snapshot());
            game.restore(SaveFile.read(save));
            assertEquals(Set.of("chest", "batch_receipts"), objectIds(game));
            assertChest(game, "chest", true);
            assertChest(game, "batch_receipts", true);
            for (String id : List.of("gain_item", "chest", "batch_receipts")) {
                trigger(game, id);
                receipts(game);
                assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", id)));
            }
            assertEquals(5, game.bag().count("herb"));
            assertEquals(2, game.bag().count("tonic"));
            assertEquals(5, game.silver());
            game = run.reset();
            assertEquals(initial, game.snapshot());
            assertFalse(Files.exists(save));
            assertEquals(Set.of("gain_item", "chest", "batch_receipts"), objectIds(game));
            assertChest(game, "chest", false);
            assertChest(game, "batch_receipts", false);
        }
    }

    @Test void isolatedObjectRearmPreservesOtherCompletionsAndRetriesAtomicFailure() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            assertFalse(interact(run, "gain_item").rebuilt());
            receipts(game, ResourceFeedback.item("金疮药", 1));
            assertFalse(interact(run, "chest").rebuilt());
            receipts(game, ResourceFeedback.item("金疮药", 1));
            assertFalse(interact(run, "batch_receipts").rebuilt());
            receipts(game, ResourceFeedback.item("金疮药", 1),
                ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(5));

            // Test-only capacity fault through the validated save contract; do not edit completion keys.
            var before = game.snapshot();
            var full = before.bag().add("herb", Inventory.LIMIT - before.bag().count("herb"));
            game.restore(new GameSave(before.world(), before.characters(), full, before.silver(), before.leaderScopes()));
            assertTrue(interact(run, "chest").rebuilt());
            receipts(game);
            assertChest(game, "chest", false);
            assertChest(game, "batch_receipts", true);
            assertFalse(objectIds(game).contains("gain_item"));
            assertTrue(interact(run, "gain_item").rebuilt());
            receipts(game);
            assertTrue(objectIds(game).contains("gain_item"));
            assertChest(game, "chest", false);
            assertChest(game, "batch_receipts", true);
            assertEquals(full, game.bag());
            assertEquals(5, game.silver());

            // Rearm the compound chest at capacity too: no partial tonic or money.
            assertTrue(interact(run, "batch_receipts").rebuilt());
            receipts(game);
            assertChest(game, "batch_receipts", false);
            assertEquals(full, game.bag());
            assertEquals(5, game.silver());
            for (String id : List.of("chest", "gain_item", "batch_receipts")) {
                assertFalse(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", id)));
                interact(run, "take_item");
                receipts(game, ResourceFeedback.item("金疮药", -1));
                assertFalse(interact(run, id).rebuilt());
                if (id.equals("batch_receipts")) {
                    receipts(game, ResourceFeedback.item("金疮药", 1),
                        ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(5));
                } else {
                    receipts(game, ResourceFeedback.item("金疮药", 1));
                }
                assertEquals(Inventory.LIMIT, game.bag().count("herb"));
                assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", id)));
            }
            assertFalse(objectIds(game).contains("gain_item"));
            assertChest(game, "chest", true);
            assertChest(game, "batch_receipts", true);
            assertEquals(3, game.bag().count("tonic"));
            assertEquals(10, game.silver());
        }
    }

    private static Set<String> objectIds(GameSession game) {
        return Set.copyOf(game.visibleMapObjects().stream().map(MapObjectCatalog.Definition::id).toList());
    }

    private static MapObjectCatalog.Definition object(GameSession game, String id) {
        return game.visibleMapObjects().stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow();
    }

    private static void assertChest(GameSession game, String id, boolean opened) {
        var chest = object(game, id);
        assertEquals(MapObjectCatalog.Kind.CHEST, chest.kind());
        assertEquals(opened, game.mapObjectOpened(chest));
        assertEquals(!opened, game.lootMarkers().stream().anyMatch(m -> m.id().equals(id)));
        assertFalse(game.runtime().map().collision().isWalkable(chest.tile()));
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
            assertEquals(expected, playback.visibleRows().stream().map(ResourceFeedbackPlayback.Row::receipt).toList());
            playback.advance(1.9, List.of());
            assertEquals(expected, playback.visibleRows().stream().map(ResourceFeedbackPlayback.Row::receipt).toList());
            playback.advance(.1, List.of());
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

    @Test void isolatedRepeatRearmsOnlyTheSelectedStationAndKeepsRealMoneyItemAndChestReceipts() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            for (int i = 1; i <= 3; i++) {
                interact(run, "gain_money");
                assertEquals(5L * i, game.silver());
                receipts(game, ResourceFeedback.money(5));
            }
            var moneyKey = new EventKey("DEBUG_ROOM", "gain_money");
            assertTrue(game.runtime().progress().completedOnce().contains(moneyKey));
            for (int i = 1; i <= 2; i++) {
                interact(run, "gain_item");
                assertEquals(2 + i, game.bag().count("herb"));
                receipts(game, ResourceFeedback.item("金疮药", 1));
                interact(run, "take_item");
                assertEquals(1 + i, game.bag().count("herb"));
                receipts(game, ResourceFeedback.item("金疮药", -1));
                interact(run, "chest");
                assertEquals(2 + i, game.bag().count("herb"));
                receipts(game, ResourceFeedback.item("金疮药", 1));
            }
            for (int i = 1; i <= 2; i++) {
                interact(run, "batch_receipts");
                assertEquals(15 + 5L * i, game.silver());
                receipts(game, ResourceFeedback.item("金疮药", 1),
                    ResourceFeedback.item("回气丹", 1), ResourceFeedback.money(5));
            }
            assertTrue(game.runtime().progress().completedOnce().contains(moneyKey));
            assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", "chest")));
            assertEquals(6, game.bag().count("herb"));
            assertEquals(3, game.bag().count("tonic"));
            var save = run.saveDirectory().resolve("manual.sav");
            SaveFile.write(save, game.snapshot());
            game.restore(SaveFile.read(save));
            interact(run, "gain_money");
            assertEquals(30, game.silver());
            receipts(game, ResourceFeedback.money(5));
        }
    }

    @Test void largeGainAndExactBalanceKeepEquipmentAndRealInsufficientFundsMessage() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            for (int i = 1; i <= 2; i++) {
                interact(run, "gain_large");
                assertEquals(10000L * i, game.silver());
                receipts(game, ResourceFeedback.money(10000));
            }
            interact(run, "equipment_shop");
            assertEquals("青溪装备铺", game.shop().name());
            assertTrue(game.tradeOptions().contains(new GameSession.TradeOption("coat", true, 12)));
            game.trade("coat", true, 1);
            receipts(game, ResourceFeedback.money(-12));
            game.closeShop();
            var bag = game.bag();
            var chars = game.snapshot().characters();
            var completed = game.runtime().progress().completedOnce();
            var result = interact(run, "balance_one");
            assertEquals(GameMessage.info("银两已重置为 1 两"), result.message());
            assertEquals(1, game.silver());
            assertEquals(bag, game.bag());
            assertEquals(chars, game.snapshot().characters());
            assertEquals(completed, game.runtime().progress().completedOnce());
            receipts(game);
            result = interact(run, "balance_one");
            assertFalse(result.rebuilt());
            assertEquals(1, game.silver());
            for (int i = 0; i < 2; i++) {
                interact(run, "spend_money");
                assertEquals(1, game.silver());
                receipts(game);
                assertEquals("银两不足，无法支付", game.notice());
                assertTrue(game.inlineNotice().isEmpty());
                assertEquals(List.of(GameMessage.warn("银两不足，无法支付")), game.drainMessages());
                assertTrue(game.drainMessages().isEmpty());
            }
            interact(run, "gain_money");
            receipts(game, ResourceFeedback.money(5));
            interact(run, "spend_money");
            assertEquals(4, game.silver());
            receipts(game, ResourceFeedback.money(-2));
            assertTrue(game.drainMessages().isEmpty());
            assertEquals(0, run.reset().silver());
            assertTrue(run.session().drainMessages().isEmpty());
        }
    }

    @Test void battleReturnGateDoesNotAffectOrdinaryDialogueAndRequiresClearReleasedFrame() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content(), bound -> 0)) {
            var game = run.session();
            var input = new BattleReturnInput();
            interact(run, "probe");
            assertNotNull(game.runtime().dialogue());
            assertTrue(input.filterConfirm(game, true));
            run.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertTrue(game.canSave());
            interact(run, "battle");
            for (int i = 0; i < 20 && game.battle().result() == BattleEngine.Result.ONGOING; i++) {
                var battle = game.battle();
                game.resolveRound(List.of(battle.combatant("char_a").mp() >= 3
                    ? BattleEngine.Command.skill("char_a", "bandit", "slash")
                    : BattleEngine.Command.attack("char_a", "bandit")));
            }
            input.acknowledge(game);
            var line = game.runtime().dialogue();
            assertNotNull(line);
            assertFalse(input.filterConfirm(game, true));
            input.rendered(game, false, false);
            assertFalse(input.filterConfirm(game, true));
            input.rendered(game, true, true);
            assertFalse(input.filterConfirm(game, true));
            assertSame(line, game.runtime().dialogue());
            input.rendered(game, true, false);
            // A new obscuring transition must not consume a previously armed confirmation.
            input.rendered(game, false, false);
            assertFalse(input.filterConfirm(game, true));
            input.rendered(game, true, false);
            assertTrue(input.filterConfirm(game, true));
            run.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertTrue(game.canSave());
            assertEquals(12, game.silver());
            interact(run, "probe");
            assertTrue(input.filterConfirm(game, true));
        }
    }

    @Test void repeatedBattleStationUsesRealBattleAfterFormerOnceCompletion() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content(), bound -> 0)) {
            var game = run.session();
            interact(run, "battle");
            for (int i = 0; i < 20 && game.battle().result() == BattleEngine.Result.ONGOING; i++) {
                var battle = game.battle();
                game.resolveRound(List.of(battle.combatant("char_a").mp() >= 3
                    ? BattleEngine.Command.skill("char_a", "bandit", "slash")
                    : BattleEngine.Command.attack("char_a", "bandit")));
            }
            assertEquals(BattleEngine.Result.VICTORY, game.battle().result());
            game.acknowledgeBattle();
            assertNotNull(game.runtime().dialogue());
            run.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertTrue(game.canSave());
            assertEquals(12, game.silver());
            var key = new EventKey("DEBUG_ROOM", "battle");
            assertTrue(game.runtime().progress().completedOnce().contains(key));
            interact(run, "battle");
            assertEquals(GameSession.Mode.BATTLE, game.mode());
            assertFalse(game.runtime().progress().completedOnce().contains(key));
        }
    }

    @Test void realGainStationHoldsMovementAndEForHalfSecondButNotForTheFullReceiptLifetime() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            interact(run, "gain_money");
            var playback = new ResourceFeedbackPlayback();
            playback.advance(0, game.drainResourceFeedback(), List.of(), true);
            assertEquals(5, game.silver());
            var origin = player(game);
            var input = new RuntimeCoordinator.Input(Direction.RIGHT, Direction.RIGHT, true, false, List.of());
            run.update(.25, playback.explorationInput(input, false));
            playback.advance(.25, game.drainResourceFeedback(), List.of(), true);
            assertEquals(origin, player(game));
            assertEquals(5, game.silver());
            run.update(.25, playback.explorationInput(input, false));
            playback.advance(.25, game.drainResourceFeedback(), List.of(), true);
            assertEquals(origin, player(game));
            assertEquals(5, game.silver());
            assertNotNull(playback.message());
            // The existing event lock requires a real all-up sample before admitting movement.
            // Do not turn the notification's masked input into a fabricated arrow release.
            assertTrue(game.runtime().suppressingArrows());
            run.update(0, playback.explorationInput(RuntimeCoordinator.Input.NONE, false));
            assertFalse(game.runtime().suppressingArrows());
            run.update(.01, playback.explorationInput(
                new RuntimeCoordinator.Input(Direction.RIGHT, null, false, false, List.of()), false));
            run.update(.01, RuntimeCoordinator.Input.NONE);
            assertEquals(new TilePosition(origin.x() + 1, origin.y()), player(game));
        }
    }

    @Test void blockedInputFinishesCommittedTileButDiscardsPreviouslyBufferedMovement() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            var origin = player(game);
            game.runtime().setConfig(new MovementConfig(.2));
            game.update(0, RuntimeCoordinator.Input.NONE);
            game.update(.01, new RuntimeCoordinator.Input(Direction.RIGHT, null, false, false, List.of()));
            game.update(.01, new RuntimeCoordinator.Input(Direction.UP, null, false, false, List.of()));
            var playback = new ResourceFeedbackPlayback();
            playback.advance(0, List.of(ResourceFeedback.money(5)), List.of(), true);
            game.update(.4, playback.explorationInput(
                new RuntimeCoordinator.Input(Direction.UP, Direction.UP, false, false, List.of()), false));
            assertEquals(new TilePosition(origin.x() + 1, origin.y()), player(game));
            assertNull(game.runtime().movement().process("player"));
        }
    }

    @Test void twoChoiceStationCancelsRetriesCommitsAndRestoresRealDiskSave() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            var initial = game.snapshot();
            var key = new EventKey("DEBUG_ROOM", "choice_two");
            var moneyKey = new EventKey("DEBUG_ROOM", "gain_money");
            interact(run, "gain_money");
            receipts(game, ResourceFeedback.money(5));
            assertFalse(openChoice(run, "choice_two", true).rebuilt());
            assertEquals("你猜是哪件宝贝？", game.runtime().dialogueChoice().prompt());
            assertEquals(List.of("jade", "flute"), game.runtime().dialogueChoice().options().stream().map(o -> o.id()).toList());
            assertFalse(game.canSave());
            assertThrows(IllegalStateException.class, game::snapshot);
            assertThrows(IllegalStateException.class, run::reset);
            var pos = player(game);
            run.update(0, new RuntimeCoordinator.Input(Direction.UP, Direction.UP, false, true, List.of()));
            assertEquals(1, game.runtime().dialogueChoiceIndex());
            run.update(.1, new RuntimeCoordinator.Input(null, Direction.UP, false, false, List.of()));
            assertEquals(1, game.runtime().dialogueChoiceIndex());
            assertEquals(pos, player(game));
            run.update(0, RuntimeCoordinator.Input.NONE);
            run.update(0, new RuntimeCoordinator.Input(null, null, true, true, List.of(), true));
            assertTrue(game.canSave());
            assertFalse(game.runtime().progress().completedOnce().contains(key));
            assertFalse(game.runtime().progress().flag("debug_choice_two_jade"));
            assertFalse(game.runtime().progress().flag("debug_choice_two_flute"));
            assertFalse(game.runtime().progress().flag("debug_choice_two_done"));
            assertTrue(game.runtime().progress().completedOnce().contains(moneyKey));

            assertFalse(openChoice(run, "choice_two", true).rebuilt());
            assertEquals(0, game.runtime().dialogueChoiceIndex());
            confirmChoiceFrame(run);
            finishChoice(run, "你选择了玉佩。", "debug_choice_two_jade");
            assertFalse(game.runtime().progress().flag("debug_choice_two_flute"));
            assertTrue(game.runtime().progress().flag("debug_choice_two_done"));
            assertTrue(game.runtime().progress().completedOnce().contains(key));
            assertEquals(5, game.silver());
            receipts(game);
            var saved = game.snapshot();
            var slot = run.saveDirectory().resolve("manual.sav");
            SaveFile.write(slot, saved);
            byte[] bytes = Files.readAllBytes(slot);
            try (var reopened = new IsolatedStoryRun(DebugRoomLauncher.content())) {
                var loaded = reopened.session();
                loaded.restore(SaveFile.read(slot));
                assertEquals(saved, loaded.snapshot());
                assertTrue(loaded.runtime().progress().completedOnce().contains(key));
                assertTrue(loaded.runtime().progress().flag("debug_choice_two_jade"));
                // Ordinary engine admission still respects ONCE after a real disk restore.
                trigger(loaded, "choice_two");
                assertNull(loaded.runtime().dialogueChoice());
                assertNull(loaded.runtime().dialogue());
                assertTrue(loaded.canSave());
                // Debug-only rearm preserves previous commits, then admits the real script again.
                assertTrue(openChoice(reopened, "choice_two", true).rebuilt());
                assertFalse(loaded.runtime().progress().completedOnce().contains(key));
                assertTrue(loaded.runtime().progress().completedOnce().contains(moneyKey));
                assertTrue(loaded.runtime().progress().flag("debug_choice_two_jade"));
                reopened.update(0, new RuntimeCoordinator.Input(Direction.DOWN, null, false, false, List.of()));
                assertEquals(1, loaded.runtime().dialogueChoiceIndex());
                confirmChoiceFrame(reopened);
                finishChoice(reopened, "你选择了竹笛。", "debug_choice_two_flute");
                assertTrue(loaded.runtime().progress().flag("debug_choice_two_jade"));
                assertTrue(loaded.runtime().progress().completedOnce().contains(key));
                assertEquals(5, loaded.silver());
                receipts(loaded);
            }
            assertArrayEquals(bytes, Files.readAllBytes(slot));
            assertEquals(saved, game.snapshot());
            assertEquals(initial, run.reset().snapshot());
            assertFalse(Files.exists(slot));
        }
    }

    @Test void fourChoiceStationExecutesEachRealBranchIndependentlyAfterReset() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var ids = List.of("coin", "book", "kite", "lantern");
            var labels = List.of("铜钱", "书卷", "纸鸢", "灯笼");
            var key = new EventKey("DEBUG_ROOM", "choice_four");
            var initial = run.session().snapshot();
            for (int selected = 0; selected < ids.size(); selected++) {
                var game = run.session();
                assertEquals(initial, game.snapshot());
                assertFalse(openChoice(run, "choice_four", false).rebuilt());
                assertEquals("请选择一件物品。", game.runtime().dialogueChoice().prompt());
                assertEquals(ids, game.runtime().dialogueChoice().options().stream().map(o -> o.id()).toList());
                assertEquals(labels, game.runtime().dialogueChoice().options().stream().map(o -> o.label()).toList());
                assertEquals(0, game.runtime().dialogueChoiceIndex());
                var pos = player(game);
                for (int i = 0; i < selected; i++) {
                    run.update(0, RuntimeCoordinator.Input.NONE);
                    run.update(0, new RuntimeCoordinator.Input(Direction.DOWN, Direction.DOWN, true, true, List.of()));
                    assertNotNull(game.runtime().dialogueChoice());
                    assertEquals(i + 1, game.runtime().dialogueChoiceIndex());
                    assertEquals(pos, player(game));
                }
                confirmChoiceFrame(run);
                assertFalse(game.runtime().progress().flag("debug_choice_four_done"));
                finishChoice(run, "你选择了" + labels.get(selected) + "。", "debug_choice_four_" + ids.get(selected));
                for (int i = 0; i < ids.size(); i++) {
                    assertEquals(i == selected, game.runtime().progress().flag("debug_choice_four_" + ids.get(i)));
                }
                assertTrue(game.runtime().progress().flag("debug_choice_four_done"));
                assertTrue(game.runtime().progress().completedOnce().contains(key));
                assertFalse(game.runtime().progress().flag("story_finished"));
                assertEquals(0, game.silver());
                receipts(game);
                assertEquals(initial.bag(), game.bag());
                var slot = run.saveDirectory().resolve("manual.sav");
                SaveFile.write(slot, game.snapshot());
                var saved = game.snapshot();
                game.restore(SaveFile.read(slot));
                assertEquals(saved, game.snapshot());
                assertEquals(initial, run.reset().snapshot());
                assertFalse(Files.exists(slot));
            }
        }
    }


    @Test void restrictedBattleStationRetainsCompanionAndNextFullBattleAfterDiskRestore() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content(), bound -> 0)) {
            var game = run.session();
            var initial = game.snapshot();
            assertEquals(List.of("char_a"), partyIds(game));
            joinCompanion(run);
            var before = game.snapshot();
            var companion = before.characters().get("char_b");
            interact(run, "battle_restricted");
            assertEquals(GameSession.Mode.BATTLE, game.mode());
            assertEquals(List.of("char_a", "char_b"), partyIds(game));
            assertEquals(List.of("char_a"), game.battle().awaitingCommands());
            assertThrows(IllegalArgumentException.class, () -> game.battle().combatant("char_b"));
            assertThrows(IllegalArgumentException.class, () -> game.resolveRound(
                List.of(BattleEngine.Command.item("char_a", "char_b", "herb"))));
            assertEquals(0, game.battle().round());
            assertFalse(game.canSave());
            winAmbush(run, "柳清禾仍在队伍，下一场可正常参战。");
            assertEquals(companion, game.snapshot().characters().get("char_b"));
            assertEquals(before.silver() + 12, game.silver());
            assertEquals(before.bag().count("herb") + 1, game.bag().count("herb"));
            assertEquals(before.bag().count("coat") + 1, game.bag().count("coat"));
            assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", "battle_restricted")));
            var saved = game.snapshot();
            var slot = run.saveDirectory().resolve("manual.sav");
            SaveFile.write(slot, saved);
            game.restore(SaveFile.read(slot));
            assertEquals(saved, game.snapshot());
            interact(run, "battle_full");
            assertEquals(GameSession.Mode.BATTLE, game.mode());
            assertEquals(Set.of("char_a", "char_b"), Set.copyOf(game.battle().awaitingCommands()));
            assertEquals(companion.hp(), game.battle().combatant("char_b").hp());
            assertEquals(companion.mp(), game.battle().combatant("char_b").mp());
            winAmbush(run, "全员参战对照结束。");
            assertEquals(saved.silver() + 12, game.silver());
            assertEquals(saved.bag().count("herb") + 1, game.bag().count("herb"));
            assertEquals(companion.experience() + 20, game.snapshot().characters().get("char_b").experience());
            assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("DEBUG_ROOM", "battle_full")));
            assertEquals(saved, SaveFile.read(slot));
            assertEquals(initial, run.reset().snapshot());
            assertFalse(Files.exists(slot));
        }
    }

    @Test void restrictedStationRejectsMissingCompanionAndRearmsOnlyAfterVictory() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content(), bound -> 0)) {
            var game = run.session();
            var before = game.snapshot();
            interact(run, "battle_full");
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            var key = new EventKey("DEBUG_ROOM", "battle_restricted");
            interact(run, "battle_restricted");
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            assertNull(game.battle());
            assertEquals("无法开始战斗：参战队员不符合要求", game.notice());
            assertEquals(before.characters(), game.snapshot().characters());
            assertEquals(before.bag(), game.bag());
            assertEquals(before.silver(), game.silver());
            assertFalse(game.runtime().progress().completedOnce().contains(key));
            assertTrue(game.canSave());
            joinCompanion(run);
            assertFalse(interact(run, "battle_restricted").rebuilt());
            winAmbush(run, "柳清禾仍在队伍，下一场可正常参战。");
            var companion = game.snapshot().characters().get("char_b");
            assertTrue(game.runtime().progress().completedOnce().contains(key));
            assertTrue(interact(run, "battle_restricted").rebuilt());
            assertEquals(GameSession.Mode.BATTLE, game.mode());
            assertFalse(game.runtime().progress().completedOnce().contains(key));
            assertEquals(List.of("char_a"), game.battle().awaitingCommands());
            assertEquals(List.of("char_a", "char_b"), partyIds(game));
            winAmbush(run, "柳清禾仍在队伍，下一场可正常参战。");
            assertEquals(companion, game.snapshot().characters().get("char_b"));
            assertEquals(24, game.silver());
            assertTrue(game.runtime().progress().completedOnce().contains(key));
        }
    }

    private static List<String> partyIds(GameSession game) {
        return game.party().stream().map(member -> member.growth().id()).toList();
    }

    private static void joinCompanion(IsolatedStoryRun run) {
        interact(run, "party_setup");
        var game = run.session();
        assertEquals("柳清禾已入队。先测试单人参战，再测试全员参战。", game.runtime().dialogue().text());
        confirmChoiceFrame(run);
        assertTrue(game.canSave());
        assertEquals(List.of("char_a", "char_b"), partyIds(game));
    }

    private static void winAmbush(IsolatedStoryRun run, String expectedDialogue) {
        var game = run.session();
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        for (int i = 0; i < 20 && game.battle().result() == BattleEngine.Result.ONGOING; i++) {
            var battle = game.battle();
            game.resolveRound(battle.awaitingCommands().stream().map(id ->
                id.equals("char_a") && battle.combatant(id).mp() >= 3
                    ? BattleEngine.Command.skill(id, "bandit", "slash")
                    : BattleEngine.Command.attack(id, "bandit")).toList());
        }
        assertEquals(BattleEngine.Result.VICTORY, game.battle().result());
        game.acknowledgeBattle();
        assertEquals(expectedDialogue, game.runtime().dialogue().text());
        confirmChoiceFrame(run);
        assertTrue(game.canSave());
    }

    @Test void inlineIconStationUsesRealRepeatableDialogueWithoutGameplaySideEffects() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            var game = run.session();
            var initial = game.snapshot();
            for (int i = 0; i < 2; i++) {
                interact(run, "dialogue_icons");
                var first = UiRichText.dialogue(game.runtime().dialogue().text());
                assertEquals(List.of(DialogueIcon.COIN, DialogueIcon.MEDICINE, DialogueIcon.QUEST, DialogueIcon.COIN),
                    first.spans().stream().filter(span -> span.icon() != null).map(UiRichText.Span::icon).toList());
                assertFalse(game.canSave());
                confirmChoiceFrame(run);
                var second = UiRichText.dialogue(game.runtime().dialogue().text());
                assertEquals(4, second.spans().stream().filter(span -> span.icon() != null).count());
                assertFalse(game.canSave());
                confirmChoiceFrame(run);
                assertTrue(game.canSave());
                assertEquals(initial.silver(), game.silver());
                assertEquals(initial.bag(), game.bag());
                assertEquals(initial.characters(), game.snapshot().characters());
                assertEquals(initial.world().flags(), game.snapshot().world().flags());
            }
            assertEquals(initial, run.reset().snapshot());
        }
    }

    private static IsolatedStoryRun.FrameResult openChoice(IsolatedStoryRun run, String station, boolean prefix) {
        var game = run.session();
        approach(game, station);
        run.update(0, RuntimeCoordinator.Input.NONE);
        var result = run.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        if (prefix) {
            assertEquals("先听完这一句，再选择。", game.runtime().dialogue().text());
            assertNull(game.runtime().dialogueChoice());
            confirmChoiceFrame(run);
        }
        assertNotNull(game.runtime().dialogueChoice());
        assertNull(game.runtime().dialogue());
        assertFalse(game.canSave());
        return result;
    }

    private static void confirmChoiceFrame(IsolatedStoryRun run) {
        run.update(0, RuntimeCoordinator.Input.NONE);
        run.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
    }

    private static void finishChoice(IsolatedStoryRun run, String line, String flag) {
        var game = run.session();
        assertNull(game.runtime().dialogueChoice());
        assertEquals(line, game.runtime().dialogue().text());
        assertFalse(game.canSave());
        assertFalse(game.runtime().progress().flag(flag));
        run.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals(line, game.runtime().dialogue().text());
        confirmChoiceFrame(run);
        assertTrue(game.runtime().progress().flag(flag));
        assertEquals("选择完毕，共同后续。", game.runtime().dialogue().text());
        assertFalse(game.canSave());
        confirmChoiceFrame(run);
        assertTrue(game.canSave());
        assertNull(game.runtime().dialogue());
    }

    private static IsolatedStoryRun.FrameResult interact(IsolatedStoryRun run, String station) {
        var game = run.session();
        approach(game, station);
        run.update(0, RuntimeCoordinator.Input.NONE);
        var result = run.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        if (game.mode() == GameSession.Mode.EXPLORING && game.runtime().dialogue() == null) {
            for (int i = 0; i < 10 && !game.canSave(); i++) {
                run.update(.01, RuntimeCoordinator.Input.NONE);
            }
            assertTrue(game.canSave());
        }
        return result;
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
