package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Chapter fixtures only. Each purchase is an independent alternative, never a basket. */
class EquipmentEconomyTest {
    @TempDir Path root;

    private record Stop(String name, GameSave save) {}

    private static List<Stop> stops(Playthrough p) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        var open = p.game.snapshot();
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        p.retrieveKite();
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("aunt", "kite_child_return");
        p.talkActor("aunt", "aunt_kite");
        p.talkActor("zhou", "zhou_medicine");
        p.talkActor("aunt", "aunt_medicine_report");
        var reward = p.game.snapshot();
        p.talkActor("zhou", "kite_repair_pay");
        p.flag("kite_repair_paid");
        var paid = p.game.snapshot();
        assertEquals(0, open.silver());
        assertEquals(5, reward.silver());
        assertEquals(3, paid.silver());
        assertEquals(Map.of("herb", 2, "tonic", 1, "sword", 1), open.bag().counts());
        assertEquals(open.bag(), reward.bag());
        assertEquals(reward.bag(), paid.bag());
        return List.of(new Stop("open", open), new Stop("reward", reward), new Stop("paid", paid));
    }

    private static void restore(Playthrough p, GameSave save) {
        p.game.restore(save);
        p.speed();
        assertEquals(save, p.game.snapshot());
    }

    private static void exchange(GameSession game, String item, boolean buy, int quantity) {
        var price = game.shop().prices().get(item);
        long change = (long) quantity * (buy ? -price.buy() : price.sell());
        long before = game.silver();
        int stock = game.bag().count(item);
        game.drainResourceFeedback();
        game.trade(item, buy, quantity);
        assertEquals(before + change, game.silver());
        assertEquals(stock + (buy ? quantity : -quantity), game.bag().count(item));
        assertEquals(List.of(ResourceFeedback.money(change)), game.drainResourceFeedback());
    }

    @Test void reconcileFullRouteWithIndividualTrades() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var p = new Playthrough(bundle);
        p.openInvestigation();
        p.interactRegion("pharmacy_shop");
        exchange(p.game, "herb", false, 1);
        assertEquals(2, p.game.silver());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("equipment_shop_door", "M09", "player");
        p.interactRegion("equipment_shop");
        exchange(p.game, "sword", false, 1);
        assertEquals(11, p.game.silver());
        exchange(p.game, "shoes", true, 1);
        assertEquals(1, p.game.silver());
        p.game.closeShop();
        var afterShop = p.game.bag();
        var end = new GameSave[1];
        ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve("full"), "full", (game, restored) -> {
            if (game.mode() == GameSession.Mode.ENDING && game.canSave()) {
                end[0] = game.snapshot();
            }
        });
        assertNotNull(end[0]);
        assertEquals(afterShop, end[0].bag());
        assertEquals(1, afterShop.count("shoes"));
        assertEquals(0, afterShop.count("sword"));
        assertEquals(p.game.silver() + 5 - 2, end[0].silver());
        assertTrue(end[0].world().flags().get("paper_kite_returned"));
        assertTrue(end[0].world().flags().get("kite_repair_paid"));
        System.out.println("F44 full cash=0,2,11,1,6,4 in=16 out=12 shoes=1 sword=0");
    }
}
