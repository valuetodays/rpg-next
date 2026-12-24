package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F10.04A2a: verify both independent NPC passages in an isolated real external pack. */
class PharmacyCustomerLifecycleCandidateTest {
    @TempDir Path directory;
    private static final String ID = "char_h";
    private static final String OUTSIDE = "q02_customer";
    private static final String INSIDE = "q02_customer_inside";
    private static final TilePosition VILLAGE_ANCHOR = new TilePosition(22, 15);
    private static final TilePosition SHOP_ANCHOR = new TilePosition(10, 6);
    private static final TilePosition VILLAGE_PASSAGE = new TilePosition(19, 15);
    private static final TilePosition SHOP_PASSAGE = new TilePosition(9, 12);

    @Test void bothPassagesAreValidatedByActualCatalogAndPlayerDoorsStaySeparate() throws Exception {
        var bundle = fixture(directory.resolve("geometry"), "");
        var catalog = bundle.chapter().catalog();
        assertEquals("M01", catalog.worldNpcHomes().get(ID).mapId());
        assertEquals(VILLAGE_ANCHOR, catalog.worldNpcHomes().get(ID).tile());
        var village = catalog.map("M01");
        var shop = catalog.map("M03");
        assertEquals(ID, village.worldNpcs().get(OUTSIDE).identity());
        assertEquals(ID, shop.worldNpcs().get(INSIDE).identity());
        assertFalse(village.npcPresence().containsKey(OUTSIDE));
        assertFalse(shop.npcPresence().containsKey(INSIDE));
        var entry = crossing(bundle, "M01", "q02_start");
        var exit = crossing(bundle, "M03", "q02_deliver");
        assertEquals(VILLAGE_PASSAGE, entry.passage().exit());
        assertEquals(SHOP_PASSAGE, entry.passage().arrival());
        assertEquals(SHOP_PASSAGE, exit.passage().exit());
        assertEquals(VILLAGE_PASSAGE, exit.passage().arrival());
        assertFalse(entry.dialogueTail());
        assertFalse(exit.dialogueTail());
        assertEquals(Set.of(new TilePosition(18, 15)), village.regions().get("pharmacy_door").tiles());
        assertEquals(Set.of(new TilePosition(8, 12)), shop.regions().get("exit_to_m01").tiles());
        assertThrows(IOException.class, () -> fixture(directory.resolve("bad-village"), "village-door"));
        assertThrows(IOException.class, () -> fixture(directory.resolve("bad-shop"), "shop-door"));
    }

    @Test void actualQ02RoundTripRetainsUniqueCustomerAndOriginalEconomy() throws Exception {
        var bundle = fixture(directory.resolve("success"), "");
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        open(p);
        var silver = p.game.silver();
        var bag = p.game.bag();
        var scopes = p.game.snapshot().leaderScopes();
        p.roundTrip(directory.resolve("outside.sav"));
        // The clerk is also an original legitimate entry into this event.
        start(p, "q02_clerk");
        remote(p, "M03", SHOP_PASSAGE);
        assertEquals(scopes, p.game.snapshot().leaderScopes());
        p.roundTrip(directory.resolve("entered.sav"));
        enterShop(p);
        p.repeatDialogue(INSIDE, "npc_q02_customer_inside_default", "我在这儿等着");
        p.roundTrip(directory.resolve("waiting.sav"));
        collect(p);
        assertTrue(herb(p));
        p.roundTrip(directory.resolve("collected.sav"));
        deliver(p);
        remote(p, "M01", VILLAGE_PASSAGE);
        assertEquals(scopes, p.game.snapshot().leaderScopes());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        p.roundTrip(directory.resolve("departed.sav"));
        leaveShop(p);
        settle(p, OUTSIDE, VILLAGE_ANCHOR);
        p.talkActor(OUTSIDE, "q02_thanks");
        p.flag("q02_thanked");
        p.repeatDialogue(OUTSIDE, "npc_q02_customer_delivered", "药拿到了");
        p.roundTrip(directory.resolve("thanked.sav"));
        p.door("pharmacy_door", "M03", "player");
        remote(p, "M01", VILLAGE_ANCHOR);
    }

    @Test void rejectedEntranceOrDeliveryDoesNotMoveCustomerAcrossOrConsumeQuestState() throws Exception {
        var valid = fixture(directory.resolve("valid"), "");
        for (String reject : List.of("start", "deliver")) {
            var p = new ChapterOnePlaythroughTest.Playthrough(fixture(directory.resolve("reject-" + reject), reject));
            open(p);
            if (reject.equals("deliver")) {
                start(p, OUTSIDE);
                enterShop(p);
                collect(p);
            }
            String map = p.map();
            String actor = reject.equals("start") ? OUTSIDE : INSIDE;
            var before = p.game.snapshot();
            if (reject.equals("start")) {
                p.talkActor(actor, "q02_start");
            } else {
                p.talkRegion("q02_counter", "q02_deliver");
            }
            assertEquals(map, p.map());
            assertFalse(p.game.runtime().progress().flag(reject.equals("start") ? "q02_started" : "q02_delivered"));
            assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey(map, "q02_" + reject)));
            assertEquals(reject.equals("deliver"), herb(p));
            assertEquals(reject.equals("deliver"), p.game.runtime().progress().flag("q02_customer_waiting_inside"));
            assertTrue(p.game.runtime().movement().positions().containsKey(actor));
            assertEquals(map, p.game.snapshot().world().worldNpcs().get(ID).mapId());
            assertEquals(before.leaderScopes(), p.game.snapshot().leaderScopes());
            assertEquals(before.silver(), p.game.silver());
            assertEquals(before.bag(), p.game.bag());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            p.roundTrip(directory.resolve("rejected-" + reject + ".sav"));
            var retry = new ChapterOnePlaythroughTest.Playthrough(valid);
            retry.game.restore(p.game.snapshot());
            retry.speed();
            settle(retry, actor, reject.equals("start") ? VILLAGE_ANCHOR : SHOP_ANCHOR);
            if (reject.equals("start")) {
                start(retry, OUTSIDE);
                remote(retry, "M03", SHOP_PASSAGE);
            } else {
                deliver(retry);
                remote(retry, "M01", VILLAGE_PASSAGE);
            }
        }
    }

    private static void open(ChapterOnePlaythroughTest.Playthrough p) {
        p.openInvestigation();
        remote(p, "M01", VILLAGE_ANCHOR);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        settle(p, OUTSIDE, VILLAGE_ANCHOR);
    }

    private static void start(ChapterOnePlaythroughTest.Playthrough p, String actor) {
        p.interactActor(actor);
        p.expectEvent("q02_start");
        var route = new HashSet<TilePosition>();
        p.drain(runtime -> {
            assertEquals("M01", runtime.map().id());
            assertFalse(runtime.progress().flag("q02_started"));
            var at = runtime.movement().positions().get(OUTSIDE);
            if (at != null) {
                route.add(at);
            }
        });
        assertTrue(route.stream().anyMatch(at -> !at.equals(VILLAGE_ANCHOR)));
        p.flag("q02_started");
        p.flag("q02_customer_waiting_inside");
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q02_start")));
    }

    private static void enterShop(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("pharmacy_door", "M03", "player");
        settle(p, INSIDE, SHOP_ANCHOR);
    }

    private static void leaveShop(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("exit_to_m01", "M01", "from_pharmacy");
    }

    private static void collect(ChapterOnePlaythroughTest.Playthrough p) {
        p.talkRegion("q02_counter", "q02_confirm");
        leaveShop(p);
        p.talkActor("net_mender", "q02_clue");
        p.door("east_exit", "M04", "player");
        p.talkRegion("q02_herb", "q02_collect");
        p.door("west_exit", "M01", "from_m04");
        enterShop(p);
    }

    private static void deliver(ChapterOnePlaythroughTest.Playthrough p) {
        p.interactRegion("q02_counter");
        p.expectEvent("q02_deliver");
        var route = new HashSet<TilePosition>();
        p.drain(runtime -> {
            assertEquals("M03", runtime.map().id());
            assertFalse(runtime.progress().flag("q02_delivered"));
            assertTrue(herb(p));
            var at = runtime.movement().positions().get(INSIDE);
            if (at != null) {
                route.add(at);
            }
        });
        assertTrue(route.stream().anyMatch(at -> !at.equals(SHOP_ANCHOR)));
        p.flag("q02_delivered");
        assertFalse(p.game.runtime().progress().flag("q02_customer_waiting_inside"));
        assertFalse(herb(p));
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M03", "q02_deliver")));
    }

    private static boolean herb(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyItems().stream().anyMatch(item -> item.id().equals("q02_herb"));
    }

    private static void remote(ChapterOnePlaythroughTest.Playthrough p, String map, TilePosition tile) {
        assertNotEquals(map, p.map());
        assertFalse(p.game.runtime().movement().positions().containsKey(OUTSIDE));
        assertFalse(p.game.runtime().movement().positions().containsKey(INSIDE));
        var state = p.game.snapshot().world().worldNpcs().get(ID);
        assertEquals(map, state.mapId());
        assertEquals(tile, state.tile());
    }

    private static void settle(ChapterOnePlaythroughTest.Playthrough p, String actor, TilePosition tile) {
        for (int i = 0; i < 1500; i++) {
            if (p.game.canSave() && tile.equals(p.game.runtime().movement().positions().get(actor))) {
                var state = p.game.snapshot().world().worldNpcs().get(ID);
                assertEquals(p.map(), state.mapId());
                assertEquals(tile, state.tile());
                assertFalse(p.game.runtime().movement().positions().containsKey(actor.equals(INSIDE) ? OUTSIDE : INSIDE));
                return;
            }
            p.game.update(.01, RuntimeCoordinator.Input.NONE);
        }
        fail("Customer did not reach " + p.map() + "/" + tile);
    }

    private static EventDefinition.CrossNpc crossing(StoryContentBundle bundle, String map, String event) {
        return assertInstanceOf(EventDefinition.CrossNpc.class, bundle.chapter().catalog().map(map).events()
            .stream().filter(e -> e.id().equals(event)).findFirst().orElseThrow().actions().getLast());
    }

    private static String replace(String source, String from, String to) {
        assertEquals(1, source.lines().filter(line -> line.equals(from)).count(), from);
        return source.replace(from, to);
    }

    private static String departure(String source, String prefix, int previousLast, String slot, String route, TilePosition exit) {
        String old = prefix + "action." + previousLast + ".";
        String next = prefix + "action." + (previousLast + 1) + ".";
        source = replace(source, prefix + "actions=" + previousLast, prefix + "actions=" + (previousLast + 1));
        source = replace(source, old + "type=COMMIT_FLAGS", old + "type=MOVE_TO\n"
            + old + "actor=" + slot + "\n" + old + "targets=" + exit.x() + "," + exit.y() + "\n"
            + next + "type=NPC_CROSS_COMMIT\n" + next + "identity=" + ID + "\n" + next + "route=" + route);
        for (String field : Set.of("expected", "updates")) {
            String line = source.lines().filter(value -> value.startsWith(old + field + "=")).findFirst().orElseThrow();
            source = replace(source, line, next + field + line.substring((old + field).length()));
        }
        return source;
    }

    private static StoryContentBundle fixture(Path root, String reject) throws Exception {
        StoryContentBundle.exportBundled(root);
        Path chapter = root.resolve("content/chapter-01-map-content.properties");
        String data = Files.readString(chapter);
        data = replace(data, "map.M01.actor.q02_customer.presence=FLAG_FALSE:q02_customer_waiting_inside",
            "map.M01.actor.q02_customer.worldNpc=" + ID + ":HOME\nmap.M01.actor.q02_customer.routine=MOVE:22,15;FACE:RIGHT;WAIT:4");
        data = replace(data, "map.M03.actor.q02_customer_inside.presence=FLAG_TRUE:q02_customer_waiting_inside",
            "map.M03.actor.q02_customer_inside.worldNpc=" + ID + ":VISIT\nmap.M03.actor.q02_customer_inside.routine=MOVE:10,6;FACE:UP;WAIT:4");
        data = departure(data, "map.M01.event.q02_start.", 25, OUTSIDE,
            "M01/19,15/M03/9,12/UP", VILLAGE_PASSAGE);
        data = departure(data, "map.M03.event.q02_deliver.", 23, INSIDE,
            "M03/9,12/M01/19,15/RIGHT", SHOP_PASSAGE);
        if (reject.equals("village-door")) {
            data = replace(data, "map.M01.event.q02_start.action.26.route=M01/19,15/M03/9,12/UP",
                "map.M01.event.q02_start.action.26.route=M01/18,15/M03/9,12/UP");
        } else if (reject.equals("shop-door")) {
            data = replace(data, "map.M03.event.q02_deliver.action.24.route=M03/9,12/M01/19,15/RIGHT",
                "map.M03.event.q02_deliver.action.24.route=M03/8,12/M01/19,15/RIGHT");
        } else if (reject.equals("start") || reject.equals("deliver")) {
            String prefix = reject.equals("start") ? "map.M01.event.q02_start.action.26.expected="
                : "map.M03.event.q02_deliver.action.24.expected=";
            String line = data.lines().filter(value -> value.startsWith(prefix)).findFirst().orElseThrow();
            data = replace(data, line, line.replace("investigation_open:true", "investigation_open:false"));
        }
        Files.writeString(chapter, data);
        return StoryContentBundle.load(root);
    }
}
