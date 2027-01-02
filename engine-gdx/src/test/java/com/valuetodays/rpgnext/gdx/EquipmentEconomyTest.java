package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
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

    private static void sellAndVisit(Playthrough p, GameSave point, int herbs, int tonics, int swords) {
        restore(p, point);
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("pharmacy_shop");
        if (herbs > 0) {
            exchange(p.game, "herb", false, herbs);
        }
        if (tonics > 0) {
            exchange(p.game, "tonic", false, tonics);
        }
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("equipment_shop_door", "M09", "player");
        p.interactRegion("equipment_shop");
        if (swords > 0) {
            exchange(p.game, "sword", false, swords);
        }
        assertEquals(point.silver() + 2L * herbs + 3L * tonics + 9L * swords, p.game.silver());
    }

    private static boolean tryPurchase(GameSession game, String item) {
        assertEquals(GameSession.Mode.SHOP, game.mode());
        long before = game.silver();
        var bag = game.bag();
        if (before < game.shop().prices().get(item).buy()) {
            game.drainResourceFeedback();
            var error = assertThrows(IllegalArgumentException.class, () -> game.trade(item, true, 1));
            assertEquals("Insufficient silver", error.getMessage());
            assertEquals(before, game.silver());
            assertEquals(bag, game.bag());
            assertTrue(game.drainResourceFeedback().isEmpty());
            return false;
        }
        exchange(game, item, true, 1);
        return true;
    }

    @Test void exhaustStartingStockAtBothCounters() throws Exception {
        var p = new Playthrough();
        var gear = new TreeSet<>(p.game.content().inventory().shop("equipment").prices().keySet());
        assertEquals(4, gear.size());
        for (var stop : stops(p)) {
            var hits = new TreeMap<String, Integer>();
            var safe = new TreeSet<String>();
            var keepSword = new TreeSet<String>();
            int attempts = 0;
            for (int h = 0; h <= 2; h++) {
                for (int t = 0; t <= 1; t++) {
                    for (int s = 0; s <= 1; s++) {
                        for (String item : gear) {
                            sellAndVisit(p, stop.save(), h, t, s);
                            attempts++;
                            if (tryPurchase(p.game, item)) {
                                hits.merge(item, 1, Integer::sum);
                                if (s == 0) {
                                    keepSword.add(item);
                                    if (h < 2) {
                                        safe.add(item);
                                    }
                                }
                            }
                            p.game.closeShop();
                            assertEquals(stop.save().world().flags(), p.game.snapshot().world().flags());
                        }
                    }
                }
            }
            assertEquals(48, attempts);
            assertEquals(stop.name().equals("reward") ? List.of("shoes") : List.of(), List.copyOf(safe));
            var expected = switch (stop.name()) {
                case "open" -> List.of();
                case "reward" -> List.of("coat", "shoes");
                case "paid" -> List.of("shoes");
                default -> throw new IllegalStateException(stop.name());
            };
            assertEquals(expected, List.copyOf(keepSword));
            System.out.printf("F44 %s attempts=%d hits=%s keepSword=%s keepSwordAndHerb=%s%n",
                stop.name(), attempts, hits, keepSword, safe);
        }
    }

    @Test void keepSwordAndLastHealThenCheckOptionalRepair() throws Exception {
        var p = new Playthrough();
        var reward = stops(p).get(1).save();
        sellAndVisit(p, reward, 1, 1, 0);
        assertTrue(tryPurchase(p.game, "shoes"));
        p.game.closeShop();
        p.game.openInventory();
        String leader = p.game.content().battle().heroGrowth().id();
        p.game.equip("shoes", leader);
        p.game.closeInventory();
        p.roundTrip(root.resolve("equipped.sav"));
        assertEquals(1, p.game.bag().count("sword"));
        assertEquals(1, p.game.bag().count("herb"));
        assertEquals(0, p.game.bag().count("tonic"));
        assertTrue(p.game.snapshot().characters().get(leader).equipment().containsValue("shoes"));
        p.door("exit_equipment_shop", "M01", "from_equipment_shop");
        p.talkActor("zhou", "kite_repair_pay");
        assertEquals("银两不足，无法支付", p.game.notice());
        assertEquals(0, p.game.silver());
        assertFalse(p.game.runtime().progress().flag("kite_repair_paid"));
        p.roundTrip(root.resolve("unpaid.sav"));
        assertFalse(p.game.runtime().progress().flag("kite_repair_paid"));
    }

    private static GameSave extra(GameSave save, int amount) {
        return new GameSave(save.world(), save.characters(), save.bag(), save.silver() + amount,
            save.leaderScopes(), save.paidBattles());
    }

    @Test void measureNoSaleCashThresholds() throws Exception {
        var p = new Playthrough();
        var prices = new TreeMap<>(p.game.content().inventory().shop("equipment").prices());
        int medicine = p.game.content().inventory().shop("medicine").prices().get("herb").buy();
        int attempts = 0;
        for (var stop : stops(p)) {
            restore(p, stop.save());
            p.door("equipment_shop_door", "M09", "player");
            var atDoor = p.game.snapshot();
            int repair = stop.name().equals("paid") ? 0 : 2;
            for (var entry : prices.entrySet()) {
                int cost = entry.getValue().buy();
                var minimum = new TreeMap<Integer, Integer>();
                for (int amount = 0; amount <= 27; amount++) {
                    restore(p, extra(atDoor, amount));
                    p.interactRegion("equipment_shop");
                    boolean bought = tryPurchase(p.game, entry.getKey());
                    attempts++;
                    assertEquals(atDoor.silver() + amount >= cost, bought);
                    if (bought) {
                        for (int reserve : new int[]{0, repair, repair + medicine}) {
                            if (p.game.silver() >= reserve) {
                                minimum.putIfAbsent(reserve, amount);
                            }
                        }
                    }
                    p.game.closeShop();
                }
                for (int reserve : new int[]{0, repair, repair + medicine}) {
                    assertEquals((long) cost + reserve - atDoor.silver(), minimum.get(reserve).longValue());
                }
                System.out.printf("F44 threshold %s %s cash=%d reserveToExtra=%s%n",
                    stop.name(), entry.getKey(), atDoor.silver(), minimum);
            }
            restore(p, atDoor);
        }
        assertEquals(336, attempts);
    }

    @Test void compareRepairBoundaryWithTheSameStock() throws Exception {
        var p = new Playthrough();
        var reward = stops(p).get(1).save();
        for (int delta : List.of(1, 2, 7)) {
            sellAndVisit(p, extra(reward, delta), 1, 1, 0);
            assertTrue(tryPurchase(p.game, "shoes"));
            p.game.closeShop();
            p.door("exit_equipment_shop", "M01", "from_equipment_shop");
            p.talkActor("zhou", "kite_repair_pay");
            assertEquals(delta >= 2, p.game.runtime().progress().flag("kite_repair_paid"));
            assertEquals(delta < 2 ? delta : delta - 2, p.game.silver());
            if (delta >= 2) {
                p.talkActor("zhou", "npc_zhou_kite_repair_paid");
                assertEquals(delta - 2, p.game.silver());
            }
            p.door("pharmacy_door", "M03", "player");
            p.interactRegion("pharmacy_shop");
            assertEquals(delta == 7, tryPurchase(p.game, "herb"));
            p.game.closeShop();
            p.roundTrip(root.resolve("variant-" + delta + ".sav"));
            assertEquals(1, p.game.bag().count("shoes"));
            assertEquals(1, p.game.bag().count("sword"));
            assertEquals(delta == 7 ? 2 : 1, p.game.bag().count("herb"));
            assertEquals(delta >= 2, p.game.runtime().progress().flag("kite_repair_paid"));
            System.out.printf("F44 variant=%d remaining=%d paid=%s herbs=%d%n", delta, p.game.silver(),
                p.game.runtime().progress().flag("kite_repair_paid"), p.game.bag().count("herb"));
        }
        restore(p, reward);
    }
}
