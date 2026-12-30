package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class EconomyScenarioTest {
    private static GameSession game(boolean full) throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            if (full) {
                source = source.replace("inventory.initial=herb:2;", "inventory.initial=herb:99;");
            }
            var g = new GameSession(ContentLoader.load(new StringReader(source)));
            g.newGame();
            return g;
        }
    }

    private static void step(GameSession g, Direction direction) {
        g.update(.2, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
    }

    private static void interact(GameSession g) {
        g.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    private static void release(GameSession g) {
        g.update(0, RuntimeCoordinator.Input.NONE);
    }

    private static void chest(GameSession g) {
        // (2,2) -> (2,3) -> (4,3), then enter (4,4) and face north;
        // approach the chest from (4,3) without stepping into its tile.
        step(g, UP);
        step(g, RIGHT);
        step(g, RIGHT);
        step(g, DOWN);
        step(g, UP);
        interact(g);
        release(g);
    }

    private static void merchant(GameSession g) {
        // From (4,3), face merchant at (2,4) from (2,3).
        step(g, LEFT);
        step(g, LEFT);
        step(g, UP);
        interact(g);
        assertEquals(GameSession.Mode.SHOP, g.mode());
    }

    private static GameSession funded(long amount) throws Exception {
        var g = game(false);
        var save = g.snapshot();
        g.restore(new GameSave(save.world(), save.characters(), save.bag(), amount, save.leaderScopes()));
        release(g);
        return g;
    }

    @Test
    void excessiveBalanceCannotBecomeASave() throws Exception {
        var snapshot = game(false).snapshot();
        for (long bad : List.of(-1L, GameSession.SILVER_LIMIT + 1, Long.MAX_VALUE)) {
            assertThrows(IllegalArgumentException.class, () ->
                new GameSave(snapshot.world(), snapshot.characters(), snapshot.bag(), bad));
        }
    }

    @Test
    void chestRemainsAvailableAndSellingIsAtomicAtCap() throws Exception {
        var g = funded(GameSession.SILVER_LIMIT - 1);
        var initialBag = g.bag();
        chest(g);
        assertEquals(GameSession.SILVER_LIMIT - 1, g.silver());
        assertEquals(initialBag, g.bag());
        assertEquals(1, g.lootMarkers().size());
        assertTrue(g.drainResourceFeedback().isEmpty());
        merchant(g);
        assertThrows(ArithmeticException.class, () -> g.trade("herb", false, 1));
        assertEquals(initialBag, g.bag());
        assertEquals(GameSession.SILVER_LIMIT - 1, g.silver());
        assertTrue(g.drainResourceFeedback().isEmpty());
        g.trade("herb", true, 1);
        g.trade("herb", false, 3);
        assertEquals(GameSession.SILVER_LIMIT, g.silver());
        assertEquals(0, g.bag().count("herb"));
    }

    @Test
    void chestMayFillLastEightSilverExactly() throws Exception {
        var g = funded(GameSession.SILVER_LIMIT - 8);
        chest(g);
        assertEquals(GameSession.SILVER_LIMIT, g.silver());
        assertEquals(1, g.bag().count("shoes"));
        assertTrue(g.lootMarkers().isEmpty());
    }

    @Test void lootAndTradeAreAtomicAndOneTime() throws Exception {
        var g = game(false);
        assertEquals(1, g.lootMarkers().size());
        chest(g);
        assertEquals(8, g.silver());
        assertEquals(3, g.bag().count("herb"));
        assertEquals(1, g.bag().count("shoes"));
        assertEquals(List.of(ResourceFeedback.item("金疮药", 1), ResourceFeedback.item("轻履", 1),
            ResourceFeedback.money(8)), g.drainResourceFeedback());
        assertTrue(g.drainResourceFeedback().isEmpty());
        assertTrue(g.lootMarkers().isEmpty());
        interact(g);
        release(g);
        assertEquals(8, g.silver());
        assertTrue(g.drainResourceFeedback().isEmpty());
        merchant(g);
        assertThrows(IllegalArgumentException.class, () -> g.trade("herb", true, 2));
        assertEquals(8, g.silver());
        assertEquals(3, g.bag().count("herb"));
        assertTrue(g.drainResourceFeedback().isEmpty());
        g.trade("herb", true, 1);
        assertEquals(3, g.silver());
        assertEquals(4, g.bag().count("herb"));
        assertEquals(List.of(ResourceFeedback.money(-5)), g.drainResourceFeedback());
        g.trade("herb", false, 1);
        assertEquals(5, g.silver());
        assertEquals(3, g.bag().count("herb"));
        assertEquals(List.of(ResourceFeedback.money(2)), g.drainResourceFeedback());
        assertThrows(IllegalArgumentException.class, () -> g.trade("letter", false, 1));
        assertTrue(g.drainResourceFeedback().isEmpty());
        g.closeShop();
        assertFalse(g.runtime().locked("player"));
        assertThrows(IllegalStateException.class, () -> g.trade("herb", true, 1));
    }

    @Test void newGameAndRestoreDiscardUnreadFeedbackWithoutChangingResources() throws Exception {
        var g = game(false);
        chest(g);
        var saved = g.snapshot();
        g.restore(saved);
        assertEquals(saved, g.snapshot());
        assertTrue(g.drainResourceFeedback().isEmpty());

        g.newGame();
        chest(g);
        g.newGame();
        assertEquals(0, g.silver());
        assertTrue(g.drainResourceFeedback().isEmpty());
    }

    @Test void fullBagLeavesEntireChestAvailableAndCountsEquippedItems() throws Exception {
        var g = game(true);
        chest(g);
        assertEquals(99, g.bag().count("herb"));
        assertEquals(0, g.silver());
        assertEquals(0, g.bag().count("shoes"));
        assertEquals(1, g.lootMarkers().size());
        assertTrue(g.drainResourceFeedback().isEmpty());
        merchant(g);
        g.trade("herb", false, 1);
        assertEquals(2, g.silver());
        g.closeShop();
        release(g);
        step(g, RIGHT);
        step(g, RIGHT);
        step(g, DOWN);
        step(g, UP);
        interact(g);
        release(g);
        assertEquals(99, g.bag().count("herb"));
        assertEquals(10, g.silver());
        assertTrue(g.lootMarkers().isEmpty());
        g.openInventory();
        g.equip("shoes", "char_a");
        assertEquals(0, g.bag().count("shoes"));
        assertEquals(1, g.owned("shoes"));
        g.unequip("char_a", Slot.SHOES);
        assertEquals(1, g.bag().count("shoes"));
    }
}
