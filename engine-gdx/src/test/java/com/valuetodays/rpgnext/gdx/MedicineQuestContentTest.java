package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F03.05 staged external content; no production quest is enabled until the full chain works. */
class MedicineQuestContentTest {
    @TempDir Path directory;

    private static final EventKey START = new EventKey("M01", "q02_start");
    private static final EventKey CONFIRM = new EventKey("M03", "q02_confirm");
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

    @Test void stagedQuestUsesRealMapInputAndPreservesEarlierLeaderAndResources() throws Exception {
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
        assertEquals(TaskState.COMPLETE, task(p).state()); // Only the staged A–D journal.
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
        p.interactRegion("q02_herb");
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().flag("q02_collected"));
        p.roundTrip(directory.resolve("clue-without-companion.sav"));
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("zhou", "q02_test_rejoin");
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.door("east_exit", "M04", "player");
        p.talkRegion("q02_herb", "q02_collect");
        p.flag("q02_collected");
        assertGuide(p);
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

    @Test void bundledProductionDoesNotExposeAnIncompleteQuest() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertFalse(p.game.runtime().movement().positions().containsKey("q02_customer"));
        assertFalse(p.game.storyTasks().stream().anyMatch(view -> view.id().equals("q02")));
    }

    private static com.valuetodays.rpgnext.core.content.StoryJournal.TaskView task(
        ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyTasks().stream().filter(view -> view.id().equals("q02")).findFirst().orElseThrow();
    }

    /** The reusable three data deltas contain no test control events. */
    static void fixture(Path source, boolean controls) throws Exception {
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        var additions = new JsonReader().parse(resource("map-additions.json"));
        for (JsonValue map : additions) {
            Path path = source.resolve(manifest.maps().get(map.name()));
            var root = new JsonReader().parse(Files.readString(path));
            int next = root.getInt("nextobjectid");
            for (JsonValue addition : map) {
                var object = new JsonReader().parse(addition.get("object").toJson(JsonWriter.OutputType.json));
                object.addChild("id", new JsonValue(next++));
                boolean found = false;
                for (JsonValue layer : root.get("layers")) {
                    if (layer.getString("name").equals(addition.getString("layer"))) {
                        layer.get("objects").addChild(object);
                        found = true;
                        break;
                    }
                }
                assertTrue(found, addition.getString("layer"));
            }
            root.get("nextobjectid").set((long) next, null);
            Files.writeString(path, root.toJson(JsonWriter.OutputType.json));
        }
        var chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        String delta = resource("chapter-additions.properties");
        data = addToList(data, "map.M01.actors", "q02_customer,q02_clerk");
        data = addToList(data, "map.M03.actors", "q02_customer_inside");
        data = addToList(data, "map.M01.events", "q02_start,q02_clue,npc_q02_customer_default,npc_q02_clerk_default");
        data = addToList(data, "map.M03.events", "q02_confirm,npc_q02_customer_inside_default");
        data = addToList(data, "map.M04.events", "q02_collect");
        data = addToList(data, "story.tasks", "q02");
        data = addToList(data, "story.items", "q02_herb");
        if (controls) {
            data = addToList(data, "map.M01.events", "q02_test_leader,q02_test_leave,q02_test_rejoin");
            delta += "\n" + CONTROLS;
        }
        Files.writeString(chapter, data.stripTrailing() + "\n\n" + delta);
        var art = source.resolve(manifest.art());
        Files.writeString(art, Files.readString(art).stripTrailing() + "\n" + resource("art-additions.properties"));
    }

    private static String addToList(String data, String key, String extra) {
        var matches = data.lines().filter(line -> line.startsWith(key + "=")).toList();
        assertEquals(1, matches.size(), key);
        String line = matches.getFirst();
        return data.replace(line, line + "," + extra);
    }

    private static String resource(String name) throws IOException {
        try (var input = MedicineQuestContentTest.class.getResourceAsStream("/q02/" + name)) {
            assertNotNull(input, name);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
