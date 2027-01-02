package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class RouteBudgetTest {
    private static final class Budget {
        long start = -1;
        long balance;
        long earned;
        long spent;
        long minimum = Long.MAX_VALUE;
        int used;
        int herb;

        void sample(GameSession game, String restored) {
            long next = game.silver();
            int current = game.bag().count("herb");
            if (start < 0) {
                start = next;
            } else {
                earned += Math.max(0, next - balance);
                spent += Math.max(0, balance - next);
                used += Math.max(0, herb - current);
            }
            minimum = Math.min(minimum, next);
            balance = next;
            herb = current;
        }
    }

    @Test void routeBudgetsAndCrossShopPrices(@TempDir Path root) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        Map<String, Integer> buys = new TreeMap<>();
        Map<String, Integer> sells = new TreeMap<>();
        bundle.base().inventory().shops().values().forEach(shop -> shop.prices().forEach((id, price) -> {
            buys.merge(id, price.buy(), Math::min);
            sells.merge(id, price.sell(), Math::max);
        }));
        assertFalse(buys.isEmpty());
        sells.forEach((id, price) -> assertTrue(price <= buys.get(id), id));
        for (String route : List.of("none", "dock", "pharmacy", "both", "full",
                "kite-first", "medicine-first", "family-first")) {
            var b = new Budget();
            ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve(route), route, b::sample);
            assertTrue(b.start >= 0 && b.minimum >= 0);
            assertEquals(b.start + b.earned - b.spent, b.balance);
            var units = new TreeMap<String, Long>();
            buys.forEach((id, price) -> units.put(id, b.balance / price));
            System.out.printf("F42 %s start=%d plus=%d minus=%d low=%d end=%d herbOut=%d herb=%d units=%s%n",
                route, b.start, b.earned, b.spent, b.minimum, b.balance, b.used, b.herb, units);
        }
    }

    @Test void spendDownAndFinishWithoutOptionalInvestigation(@TempDir Path root) throws Exception {
        var suite = new ChapterOnePlaythroughTest();
        suite.directory = root;
        var p = new ChapterOnePlaythroughTest.Playthrough();
        suite.playToExit(p, false, false, true, false, trial -> {
            trial.interactRegion("pharmacy_shop");
            var game = trial.game;
            var price = game.shop().prices().get("herb");
            assertEquals(0, game.silver());
            assertThrows(IllegalArgumentException.class, () -> game.trade("herb", true, 1));
            game.trade("tonic", false, 1);
            game.trade("herb", false, 1);
            long start = game.silver();
            assertEquals(game.shop().prices().get("tonic").sell() + price.sell(), start);
            int herbs = game.bag().count("herb");
            int count = Math.toIntExact(start / price.buy());
            assertTrue(count > 0);
            game.trade("herb", true, count);
            assertEquals(start % price.buy(), game.silver());
            assertThrows(IllegalArgumentException.class, () -> game.trade("herb", true, 1));
            assertEquals(start % price.buy(), game.silver());
            assertEquals(herbs + count, game.bag().count("herb"));
            game.closeShop();
            System.out.printf("F42 buy=%d paid=%d remaining=%d%n", count, start - game.silver(), game.silver());
        });
        suite.finishChapter(p, false);
        assertTrue(p.game.completed());
        System.out.printf("F42 chapter=complete silver=%d%n", p.game.silver());
    }
}
