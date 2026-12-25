package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Q02 uses the bundled production content; only test controls and fault injection are isolated. */
class MedicineQuestContentTest {
    @TempDir Path directory;

    private static final EventKey START = new EventKey("M01", "q02_start");
    private static final EventKey CONFIRM = new EventKey("M03", "q02_confirm");
    private static final EventKey DELIVER = new EventKey("M03", "q02_deliver");
    private static final EventKey THANKS = new EventKey("M01", "q02_thanks");
    private static final String CONTROLS = """
        map.M01.event.q02_test_leader.triggers=ACTOR:net_mender
        map.M01.event.q02_test_leader.conditions=FLAG_TRUE:investigation_open;PARTY_HAS:char_b;FLAG_FALSE:q02_confirmed
        map.M01.event.q02_test_leader.actions=2
        map.M01.event.q02_test_leader.action.1.type=SAY
        map.M01.event.q02_test_leader.action.1.speaker=测试
        map.M01.event.q02_test_leader.action.1.text=测试队伍状态。
        map.M01.event.q02_test_leader.action.2.type=SET_MAP_LEADER
        map.M01.event.q02_test_leader.action.2.scope=fixture.q02.previous
        map.M01.event.q02_test_leader.action.2.target=char_b
        map.M01.event.q02_test_leader.repeat=REPEATABLE
        map.M01.event.q02_test_leader.priority=1000
        map.M01.event.q02_test_leader.lock=ALL

        map.M01.event.q02_test_leave.triggers=ACTOR:aunt
        map.M01.event.q02_test_leave.conditions=FLAG_TRUE:investigation_open;PARTY_HAS:char_b
        map.M01.event.q02_test_leave.actions=2
        map.M01.event.q02_test_leave.action.1.type=SAY
        map.M01.event.q02_test_leave.action.1.speaker=测试
        map.M01.event.q02_test_leave.action.1.text=测试队伍状态。
        map.M01.event.q02_test_leave.action.2.type=SET_FLAG
        map.M01.event.q02_test_leave.action.2.flag=healer_joined
        map.M01.event.q02_test_leave.action.2.value=false
        map.M01.event.q02_test_leave.repeat=REPEATABLE
        map.M01.event.q02_test_leave.priority=1000
        map.M01.event.q02_test_leave.lock=ALL

        map.M01.event.q02_test_rejoin.triggers=ACTOR:zhou
        map.M01.event.q02_test_rejoin.conditions=FLAG_TRUE:investigation_open;PARTY_LACKS:char_b
        map.M01.event.q02_test_rejoin.actions=2
        map.M01.event.q02_test_rejoin.action.1.type=SAY
        map.M01.event.q02_test_rejoin.action.1.speaker=测试
        map.M01.event.q02_test_rejoin.action.1.text=测试队伍状态。
        map.M01.event.q02_test_rejoin.action.2.type=SET_FLAG
        map.M01.event.q02_test_rejoin.action.2.flag=healer_joined
        map.M01.event.q02_test_rejoin.action.2.value=true
        map.M01.event.q02_test_rejoin.repeat=REPEATABLE
        map.M01.event.q02_test_rejoin.priority=1000
        map.M01.event.q02_test_rejoin.lock=ALL
        """;

    @Test void pharmacyExteriorCompanionWalksFromLeaderBeforeFirstLineFromEveryApproach() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        var before = p.game.snapshot();
        var goal = new TilePosition(23, 20);
        for (Direction direction : Direction.values()) {
            p.game.restore(before);
            p.speed();
            p.interactActorFrom("q02_customer", direction);
            p.expectEvent("q02_start");
            var visited = new ArrayList<TilePosition>();
            var firstLine = new boolean[1];
            p.drain(runtime -> {
                var positions = runtime.movement().positions();
                var companion = positions.get("liuqinghe");
                if (companion != null && !firstLine[0]) {
                    if (visited.isEmpty()) {
                        var leader = positions.get("player");
                        assertEquals(1, Math.abs(leader.x() - companion.x()) + Math.abs(leader.y() - companion.y()));
                        assertNotEquals(goal, companion);
                        assertNull(runtime.dialogue());
                        assertNotNull(runtime.movement().process("liuqinghe"));
                    } else {
                        var previous = visited.getLast();
                        assertTrue(Math.abs(previous.x() - companion.x()) + Math.abs(previous.y() - companion.y()) <= 1);
                    }
                    assertTrue(runtime.map().collision().isWalkable(companion));
                    assertEquals("liuqinghe", runtime.movement().occupantAt(companion));
                    visited.add(companion);
                }
                if (runtime.dialogue() != null && !firstLine[0]) {
                    assertEquals("前些日子还只要三十文，怎么今日就要五十文了？", runtime.dialogue().text());
                    assertEquals(goal, companion);
                    assertNull(runtime.movement().process("liuqinghe"));
                    assertEquals(Direction.RIGHT, runtime.facing("liuqinghe"));
                    firstLine[0] = true;
                }
            });
            assertTrue(firstLine[0]);
            assertTrue(visited.stream().distinct().count() >= 2);
            p.flag("q02_started");
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            p.roundTrip(directory.resolve("entrance-" + direction + ".sav"));
        }
    }

    @Test void productionQuestUsesRealMapInputAndPreservesEarlierLeaderAndResources() throws Exception {
        Path source = directory.resolve("medicine");
        fixture(source, true);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        p.repeatDialogue("q02_customer", "npc_q02_customer_default", "配齐");
        p.repeatDialogue("q02_clerk", "npc_q02_clerk_default", "进货");
        assertEquals(TaskState.NOT_STARTED, task(p).state());
        assertFalse(p.game.runtime().progress().completedOnce().contains(START));

        p.openInvestigation();
        assertFalse(p.game.runtime().movement().positions().containsKey("q02_customer_inside"));
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().completedOnce().contains(CONFIRM));
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_test_leader");
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        var previous = p.game.snapshot().leaderScopes();
        assertEquals(1, previous.size());
        var silver = p.game.silver();
        var bag = p.game.bag();
        var held = List.copyOf(p.game.storyItems());
        var lines = new ArrayList<String>();
        p.interactActor("q02_clerk");
        p.expectEvent("q02_start");
        p.drain(runtime -> {
            assertFalse(runtime.progress().flag("q02_started"));
            assertFalse(runtime.progress().flag("q02_customer_waiting_inside"));
            if (runtime.dialogue() != null) {
                String line = runtime.dialogue().text();
                if (!lines.contains(line)) {
                    lines.add(line);
                }
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                assertEquals(new TilePosition(22, 19), runtime.movement().position("player"));
                assertEquals(new TilePosition(23, 20), runtime.movement().position("liuqinghe"));
                if (line.equals("先等等。")) {
                    assertEquals(Direction.UP, runtime.facing("player"));
                    assertEquals(Direction.LEFT, runtime.facing("liuqinghe"));
                }
                if (line.equals("能让我看看药方吗？")) {
                    assertEquals(Direction.RIGHT, runtime.facing("player"));
                    assertEquals(Direction.LEFT, runtime.facing("liuqinghe"));
                }
            }
        });
        assertTrue(lines.contains("能让我看看药方吗？"));
        assertTrue(lines.contains("那我去铺里等二位。"));
        p.flag("q02_started");
        p.flag("q02_customer_waiting_inside");
        assertTrue(p.game.runtime().progress().completedOnce().contains(START));
        assertFalse(p.game.runtime().movement().positions().containsKey("q02_customer"));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(previous, p.game.snapshot().leaderScopes());
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(TaskState.ACTIVE, task(p).state());
        assertEquals("去药铺柜台左边询问掌柜。", task(p).objective());
        p.repeatDialogue("q02_clerk", "npc_q02_clerk_default", "进货");
        p.roundTrip(directory.resolve("accepted.sav"));
        assertEquals(previous, p.game.snapshot().leaderScopes());

        p.door("pharmacy_door", "M03", "player");
        assertEquals(new TilePosition(10, 7), p.game.runtime().movement().position("q02_customer_inside"));
        p.repeatDialogue("q02_customer_inside", "npc_q02_customer_inside_default", "等着");
        p.interactRegion("q02_counter");
        p.expectEvent("q02_confirm");
        var confirmLines = new ArrayList<String>();
        p.drain(runtime -> {
            assertFalse(runtime.progress().flag("q02_confirmed"));
            if (runtime.dialogue() != null) {
                String line = runtime.dialogue().text();
                if (!confirmLines.contains(line)) {
                    confirmLines.add(line);
                }
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                assertEquals(new TilePosition(11, 8), runtime.movement().position("player"));
                assertEquals(new TilePosition(10, 8), runtime.movement().position("liuqinghe"));
                if (line.contains("咱们问问")) {
                    assertEquals(Direction.RIGHT, runtime.facing("liuqinghe"));
                }
            }
        });
        assertTrue(confirmLines.stream().anyMatch(line -> line.contains("白沿草")));
        assertTrue(confirmLines.stream().anyMatch(line -> line.contains("三十文")));
        p.flag("q02_confirmed");
        assertTrue(p.game.runtime().progress().completedOnce().contains(CONFIRM));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(previous, p.game.snapshot().leaderScopes());
        assertEquals(TaskState.ACTIVE, task(p).state());
        assertEquals("向修网村民询问白沿草的下落。", task(p).objective());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(held, p.game.storyItems());
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        p.roundTrip(directory.resolve("confirmed.sav"));
        assertEquals(previous, p.game.snapshot().leaderScopes());

        // Q02 does not consume the adjacent original story inquiry or shop.
        p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
        p.flag("pharmacy_investigated");
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
    }

    @Test void actualDepartureBlocksBothScenesButRejoiningPreservesTheQuest() throws Exception {
        Path source = directory.resolve("medicine-members");
        fixture(source, true);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("aunt", "q02_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.repeatDialogue("q02_customer", "npc_q02_customer_default", "配齐");
        assertFalse(p.game.runtime().progress().completedOnce().contains(START));
        p.talkActor("zhou", "q02_test_rejoin");
        assertTrue(p.game.isActiveIdentity("char_b"));
        p.talkActor("q02_customer", "q02_start");
        p.talkActor("aunt", "q02_test_leave");
        p.door("pharmacy_door", "M03", "player");
        p.roundTrip(directory.resolve("without-companion.sav"));
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.repeatDialogue("q02_customer_inside", "npc_q02_customer_inside_default", "等着");
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().completedOnce().contains(CONFIRM));
        assertFalse(p.game.runtime().progress().flag("q02_confirmed"));
        p.flag("q02_started");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("zhou", "q02_test_rejoin");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.flag("q02_confirmed");
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(Set.of(), Set.copyOf(p.game.snapshot().leaderScopes()));
    }

    @Test void clueAndCollectionUseRealInputAndPreserveGuideAcrossMapsAndSaves() throws Exception {
        var p = confirmed("collection", false);
        var silver = p.game.silver();
        var bag = p.game.bag();
        var held = List.copyOf(p.game.storyItems());
        p.door("east_exit", "M04", "player");
        p.interactRegion("q02_herb");
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().flag("q02_collected"));
        p.door("west_exit", "M01", "from_m04");

        p.interactActor("net_mender");
        p.expectEvent("q02_clue");
        var lines = new ArrayList<String>();
        p.drain(runtime -> {
            assertFalse(runtime.progress().flag("q02_clue"));
            if (runtime.dialogue() != null) {
                String line = runtime.dialogue().text();
                if (!lines.contains(line)) {
                    lines.add(line);
                }
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                assertEquals(new TilePosition(6, 14), runtime.movement().position("player"));
                assertEquals(new TilePosition(7, 14), runtime.movement().position("liuqinghe"));
                if (line.equals("你认得？")) {
                    assertEquals(Direction.RIGHT, runtime.facing("player"));
                    assertEquals(Direction.DOWN, runtime.facing("liuqinghe"));
                }
                if (line.equals("见过实物才能认准。跟我来。")) {
                    assertEquals(Direction.LEFT, runtime.facing("liuqinghe"));
                }
            }
        });
        assertTrue(lines.contains("见过实物才能认准。跟我来。"));
        p.flag("q02_clue");
        assertGuide(p);
        assertEquals("前往旧渡口东边寻找白沿草。", task(p).objective());
        p.talkActor("net_mender", "net_mender_chat");
        p.repeatDialogue("net_mender", "npc_net_mender_default", "网");
        p.roundTrip(directory.resolve("clue.sav"));
        assertGuide(p);
        p.door("east_exit", "M04", "player");
        assertGuide(p);
        p.roundTrip(directory.resolve("before-collect.sav"));

        p.interactRegion("q02_herb");
        p.expectEvent("q02_collect");
        p.drain(runtime -> {
            assertFalse(runtime.progress().flag("q02_identified"));
            assertFalse(runtime.progress().flag("q02_collected"));
            assertEquals(held, p.game.storyItems());
            if (runtime.dialogue() != null) {
                assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
                assertFalse(runtime.movement().positions().containsKey("liuqinghe"));
                assertEquals(new TilePosition(17, 9), runtime.movement().position("player"));
                assertEquals(Direction.DOWN, runtime.facing("player"));
            }
        });
        p.flag("q02_identified");
        p.flag("q02_collected");
        assertGuide(p);
        assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q02_herb")).count());
        assertEquals(held, p.game.storyItems().stream().filter(item -> !item.id().equals("q02_herb")).toList());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(TaskState.ACTIVE, task(p).state());
        assertEquals("带白沿草回药铺柜台左边交给掌柜。", task(p).objective());
        p.interactRegion("q02_herb");
        assertNull(p.game.runtime().activeEvent());
        p.roundTrip(directory.resolve("collected.sav"));
        p.door("west_exit", "M01", "from_m04");
        assertGuide(p);
        assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q02_herb")).count());
    }

    @Test void missingCompanionBlocksClueAndCollectionAndRejoinCanResumeGuide() throws Exception {
        var p = confirmed("collection-members", true);
        p.talkActor("aunt", "q02_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.talkActor("net_mender", "net_mender_chat");
        assertFalse(p.game.runtime().progress().flag("q02_clue"));
        p.talkActor("zhou", "q02_test_rejoin");
        p.talkActor("net_mender", "q02_clue");
        assertGuide(p);
        p.talkActor("aunt", "q02_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.door("east_exit", "M04", "player");
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.interactRegion("q02_herb");
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().flag("q02_collected"));
        p.roundTrip(directory.resolve("clue-without-companion.sav"));
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("zhou", "q02_test_rejoin");
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.door("east_exit", "M04", "player");
        assertEquals(List.of("q02_herb"), p.game.visibleMapObjects().stream().map(it -> it.id()).toList());
        p.talkRegion("q02_herb", "q02_collect");
        assertTrue(p.game.visibleMapObjects().isEmpty());
        p.flag("q02_collected");
        assertGuide(p);
    }

    @Test void deliveryReleasesOnlyItsOwnScopesAndAtomicallyMovesCustomerAndHerb() throws Exception {
        Path source = directory.resolve("delivery");
        fixture(source, true);
        var p = collected(source, true);
        var before = p.game.snapshot().leaderScopes();
        assertEquals(List.of("fixture.q02.previous", "chapter01.q02.guide"),
            before.stream().map(scope -> scope.scope()).toList());
        var silver = p.game.silver();
        var bag = p.game.bag();
        var held = List.copyOf(p.game.storyItems());
        p.roundTrip(directory.resolve("before-delivery.sav"));
        assertEquals(before, p.game.snapshot().leaderScopes());
        p.interactRegion("q02_counter");
        p.expectEvent("q02_deliver");
        var lines = new ArrayList<String>();
        p.drain(runtime -> {
            boolean departed = runtime.progress().flag("q02_delivered");
            assertEquals(!departed, runtime.progress().flag("q02_customer_waiting_inside"));
            assertEquals(departed ? held.stream().filter(item -> !item.id().equals("q02_herb")).toList() : held,
                p.game.storyItems());
            assertEquals(!departed, runtime.movement().positions().containsKey("q02_customer_inside"));
            assertFalse(runtime.progress().completedOnce().contains(DELIVER));
            assertFalse(p.game.canSave());
            if (runtime.dialogue() != null) {
                String line = runtime.dialogue().text();
                if (!lines.contains(line)) {
                    lines.add(line);
                }
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                assertEquals(new TilePosition(11, 8), runtime.movement().position("player"));
                assertEquals(new TilePosition(10, 8), runtime.movement().position("liuqinghe"));
                boolean privateLine = line.contains("银子倒未必") || line.equals("那也得看是什么事情。走吧。");
                assertEquals(privateLine, departed, line);
                if (line.contains("银子倒未必")) {
                    assertEquals(Direction.LEFT, runtime.facing("player"));
                    assertEquals(Direction.UP, runtime.facing("liuqinghe"));
                }
                if (line.equals("那也得看是什么事情。走吧。")) {
                    assertEquals(Direction.RIGHT, runtime.facing("liuqinghe"));
                }
            }
        });
        assertEquals(List.of("掌柜，您看看这些白沿草，够不够？", "是这味，够了。其余的我这就给你配。",
            "三十文，对吧？", "对，三十文。", "多谢二位，我先到门外去。",
            "看来有些事情，银子倒未必比医术管用。", "那也得看是什么事情。走吧。"), lines);
        assertDelivered(p);
        assertEquals(List.of(before.getFirst()), p.game.snapshot().leaderScopes());
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(held.stream().filter(item -> !item.id().equals("q02_herb")).toList(), p.game.storyItems());
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        p.roundTrip(directory.resolve("delivered.sav"));
        assertDelivered(p);
        p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
        p.flag("pharmacy_investigated");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertTrue(p.game.runtime().movement().positions().containsKey("q02_customer"));
        p.door("pharmacy_door", "M03", "player");
        assertDelivered(p);
        assertEquals(List.of(before.getFirst()), p.game.snapshot().leaderScopes());
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
    }

    @Test void deliveryRequiresActualCompanionAndCanResumeAfterDeparture() throws Exception {
        Path source = directory.resolve("delivery-members");
        fixture(source, true);
        var p = collected(source, false);
        assertGuide(p);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("aunt", "q02_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        assertAwaitingDelivery(p);
        p.roundTrip(directory.resolve("delivery-without-companion.sav"));
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("zhou", "q02_test_rejoin");
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_deliver");
        assertDelivered(p);
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("aunt", "q02_test_leave");
        p.repeatDialogue("q02_customer", "npc_q02_customer_delivered", "药拿到了");
        assertFalse(p.game.runtime().progress().completedOnce().contains(THANKS));
        assertFalse(p.game.runtime().progress().flag("q02_thanked"));
        p.roundTrip(directory.resolve("thanks-without-companion.sav"));
        p.talkActor("zhou", "q02_test_rejoin");
        p.talkActor("q02_customer", "q02_thanks");
        assertThanks(p);
        p.repeatDialogue("q02_customer", "npc_q02_customer_delivered", "药拿到了");
        p.repeatDialogue("q02_clerk", "npc_q02_clerk_delivered", "货还在路上");
    }

    @Test void cancelledOrRejectedFinalTransitionRollsBackGuideAndRetainsHerb() throws Exception {
        for (boolean cancel : List.of(true, false)) {
            Path source = directory.resolve("delivery-interrupt-" + cancel);
            fixture(source, true);
            var manifest = StoryContentBundle.load(source).manifest();
            Path chapter = source.resolve(manifest.chapter());
            String data = Files.readString(chapter);
            String prefix = "map.M03.event.q02_deliver.";
            if (cancel) {
                // Test-only interruption immediately before the guarded departure: no cancel is
                // permitted after commit. Preserve the cancellation and guide rollback assertions.
                var original = data.lines().toList();
                var shifted = new ArrayList<String>();
                for (String line : original) {
                    boolean moved = false;
                    for (int index = 15; index <= 24; index++) {
                        String oldPrefix = prefix + "action." + index + ".";
                        if (line.startsWith(oldPrefix)) {
                            shifted.add(prefix + "action." + (index + 1) + "." + line.substring(oldPrefix.length()));
                            moved = true;
                            break;
                        }
                    }
                    if (!moved) {
                        shifted.add(line.equals(prefix + "actions=24") ? prefix + "actions=25" : line);
                    }
                }
                shifted.add(prefix + "action.15.type=CONFIRM");
                shifted.add(prefix + "action.15.prompt=测试取消？");
                data = String.join("\n", shifted) + "\n";
            } else {
                // A known read-only guard is intentionally wrong, leaving the actual updates valid.
                String guard = prefix + "action.16.expected=investigation_open:true";
                assertTrue(data.contains(guard));
                data = data.replace(guard, prefix + "action.16.expected=investigation_open:false");
            }
            Files.writeString(chapter, data);
            var p = collected(source, true);
            var before = p.game.snapshot().leaderScopes();
            var held = List.copyOf(p.game.storyItems());
            var bag = p.game.bag();
            var silver = p.game.silver();
            p.interactRegion("q02_counter");
            p.expectEvent("q02_deliver");
            if (cancel) {
                for (int i = 0; i < 2048 && p.game.runtime().activeEvent() != null
                        && p.game.runtime().choicePrompt() == null; i++) {
                    if (p.game.runtime().dialogue() != null) {
                        p.game.update(0, new com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input(
                            null, null, false, true, List.of()));
                    } else {
                        p.game.update(.05, com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input.NONE);
                    }
                }
                assertNotNull(p.game.runtime().choicePrompt());
                p.game.update(0, new com.valuetodays.rpgnext.core.event.RuntimeCoordinator.Input(
                    null, null, false, false, List.of(), true));
            } else {
                p.drain();
                assertTrue(p.game.runtime().history().stream().anyMatch(t -> "NPC_CROSS_COMMIT".equals(t.actionType())
                    && t.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.FAILED));
            }
            assertNull(p.game.runtime().activeEvent());
            assertTrue(p.game.canSave());
            assertAwaitingDelivery(p);
            assertEquals(before, p.game.snapshot().leaderScopes());
            assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            assertEquals(held, p.game.storyItems());
            assertEquals(bag, p.game.bag());
            assertEquals(silver, p.game.silver());
            p.roundTrip(directory.resolve("interrupted-" + cancel + ".sav"));
            assertAwaitingDelivery(p);
            assertEquals(before, p.game.snapshot().leaderScopes());
        }
    }

    private static void assertAwaitingDelivery(ChapterOnePlaythroughTest.Playthrough p) {
        assertFalse(p.game.runtime().progress().flag("q02_delivered"));
        assertTrue(p.game.runtime().progress().flag("q02_customer_waiting_inside"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(DELIVER));
        assertTrue(p.game.runtime().movement().positions().containsKey("q02_customer_inside"));
        assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q02_herb")).count());
        assertEquals(TaskState.ACTIVE, task(p).state());
    }

    private static void assertDelivered(ChapterOnePlaythroughTest.Playthrough p) {
        p.flag("q02_delivered");
        assertFalse(p.game.runtime().progress().flag("q02_customer_waiting_inside"));
        assertTrue(p.game.runtime().progress().completedOnce().contains(DELIVER));
        assertFalse(p.game.runtime().movement().positions().containsKey("q02_customer_inside"));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertTrue(p.game.storyItems().stream().noneMatch(item -> item.id().equals("q02_herb")));
        assertFalse(p.game.runtime().progress().flag("q02_thanked"));
        assertEquals(TaskState.ACTIVE, task(p).state());
        assertEquals("到药铺外与妇人告别。", task(p).objective());
    }

    private ChapterOnePlaythroughTest.Playthrough collected(Path source, boolean previous) throws Exception {
        return collected(new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source)), previous);
    }

    private ChapterOnePlaythroughTest.Playthrough collected(ChapterOnePlaythroughTest.Playthrough p, boolean previous) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        if (previous) {
            p.talkActor("net_mender", "q02_test_leader");
        }
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        // Revisiting the counter before gathering must not play delivery.
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().completedOnce().contains(DELIVER));
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        p.talkRegion("q02_herb", "q02_collect");
        p.door("west_exit", "M01", "from_m04");
        p.door("pharmacy_door", "M03", "player");
        assertAwaitingDelivery(p);
        return p;
    }

    private ChapterOnePlaythroughTest.Playthrough confirmed(String name, boolean controls) throws Exception {
        Path source = directory.resolve(name);
        fixture(source, controls);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        return p;
    }

    private static void assertGuide(ChapterOnePlaythroughTest.Playthrough p) {
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(List.of(new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope(
            "chapter01.q02.guide", "char_b")), p.game.snapshot().leaderScopes());
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
    }

    @Test void bundledProductionCompletesFullQuestAndKeepsResourcesAndRepeatableDialogue() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertTrue(p.game.runtime().movement().positions().containsKey("q02_customer"));
        assertEquals(TaskState.NOT_STARTED, task(p).state());
        p.repeatDialogue("q02_customer", "npc_q02_customer_default", "配齐");
        var silver = p.game.silver();
        var bag = p.game.bag();
        var held = List.copyOf(p.game.storyItems());
        collected(p, false);
        assertGuide(p);
        p.talkRegion("q02_counter", "q02_deliver");
        assertDelivered(p);
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertTrue(p.game.runtime().movement().positions().containsKey("q02_customer"));
        p.interactActor("q02_customer");
        p.expectEvent("q02_thanks");
        assertEquals("药已配齐了，真是多亏二位。我这就回去了。", p.game.runtime().dialogue().text());
        assertFalse(p.game.runtime().progress().flag("q02_thanked"));
        p.drain();
        assertThanks(p);
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(held, p.game.storyItems());
        p.repeatDialogue("q02_customer", "npc_q02_customer_delivered", "药拿到了");
        p.repeatDialogue("q02_clerk", "npc_q02_clerk_delivered", "货还在路上");
        p.roundTrip(directory.resolve("thanks.sav"));
        assertThanks(p);
        p.repeatDialogue("q02_customer", "npc_q02_customer_delivered", "药拿到了");
        p.repeatDialogue("q02_clerk", "npc_q02_clerk_delivered", "货还在路上");
        p.door("pharmacy_door", "M03", "player");
        assertFalse(p.game.runtime().movement().positions().containsKey("q02_customer_inside"));
        p.interactRegion("q02_counter");
        assertNull(p.game.runtime().activeEvent());
        assertThanks(p);
    }

    private static void assertThanks(ChapterOnePlaythroughTest.Playthrough p) {
        p.flag("q02_delivered");
        p.flag("q02_thanked");
        assertTrue(p.game.runtime().progress().completedOnce().contains(THANKS));
        assertEquals(TaskState.COMPLETE, task(p).state());
        assertTrue(p.game.storyItems().stream().noneMatch(item -> item.id().equals("q02_herb")));
    }

    private static com.valuetodays.rpgnext.core.content.StoryJournal.TaskView task(
        ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyTasks().stream().filter(view -> view.id().equals("q02")).findFirst().orElseThrow();
    }

    /** Export production content verbatim; append only controls when explicitly requested. */
    static void fixture(Path source, boolean controls) throws Exception {
        StoryContentBundle.exportBundled(source);
        if (controls) {
            var manifest = StoryContentBundle.load(source).manifest();
            var chapter = source.resolve(manifest.chapter());
            String data = Files.readString(chapter);
            data = addToList(data, "map.M01.events", "q02_test_leader,q02_test_leave,q02_test_rejoin");
            Files.writeString(chapter, data.stripTrailing() + "\n\n" + CONTROLS);
        }
    }

    private static String addToList(String data, String key, String extra) {
        var matches = data.lines().filter(line -> line.startsWith(key + "=")).toList();
        assertEquals(1, matches.size(), key);
        String line = matches.getFirst();
        return data.replace(line, line + "," + extra);
    }

}
