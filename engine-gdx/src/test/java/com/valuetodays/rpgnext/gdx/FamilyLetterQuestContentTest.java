package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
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

/** F04.03: staged external data, existing production map geometry and actual player input. */
class FamilyLetterQuestContentTest {
    @TempDir Path directory;

    private static final String CONTROLS = """
        map.M01.event.q03_test_leader.triggers=ACTOR:net_mender
        map.M01.event.q03_test_leader.conditions=FLAG_TRUE:investigation_open;PARTY_HAS:char_b
        map.M01.event.q03_test_leader.actions=2
        map.M01.event.q03_test_leader.action.1.type=SAY
        map.M01.event.q03_test_leader.action.1.speaker=测试
        map.M01.event.q03_test_leader.action.1.text=测试队伍状态。
        map.M01.event.q03_test_leader.action.2.type=SET_MAP_LEADER
        map.M01.event.q03_test_leader.action.2.scope=fixture.q03.previous
        map.M01.event.q03_test_leader.action.2.target=char_b
        map.M01.event.q03_test_leader.repeat=REPEATABLE
        map.M01.event.q03_test_leader.priority=1000
        map.M01.event.q03_test_leader.lock=ALL

        map.M01.event.q03_test_leave.triggers=ACTOR:aunt
        map.M01.event.q03_test_leave.conditions=FLAG_TRUE:investigation_open;PARTY_HAS:char_b
        map.M01.event.q03_test_leave.actions=2
        map.M01.event.q03_test_leave.action.1.type=SAY
        map.M01.event.q03_test_leave.action.1.speaker=测试
        map.M01.event.q03_test_leave.action.1.text=测试队伍状态。
        map.M01.event.q03_test_leave.action.2.type=SET_FLAG
        map.M01.event.q03_test_leave.action.2.flag=healer_joined
        map.M01.event.q03_test_leave.action.2.value=false
        map.M01.event.q03_test_leave.repeat=REPEATABLE
        map.M01.event.q03_test_leave.priority=1000
        map.M01.event.q03_test_leave.lock=ALL

        map.M01.event.q03_test_rejoin.triggers=ACTOR:zhou
        map.M01.event.q03_test_rejoin.conditions=FLAG_TRUE:investigation_open;PARTY_LACKS:char_b
        map.M01.event.q03_test_rejoin.actions=2
        map.M01.event.q03_test_rejoin.action.1.type=SAY
        map.M01.event.q03_test_rejoin.action.1.speaker=测试
        map.M01.event.q03_test_rejoin.action.1.text=测试队伍状态。
        map.M01.event.q03_test_rejoin.action.2.type=SET_FLAG
        map.M01.event.q03_test_rejoin.action.2.flag=healer_joined
        map.M01.event.q03_test_rejoin.action.2.value=true
        map.M01.event.q03_test_rejoin.repeat=REPEATABLE
        map.M01.event.q03_test_rejoin.priority=1000
        map.M01.event.q03_test_rejoin.lock=ALL
        """;


    @Test void startAndBothOptionalCluesUseActualInputAndPreserveLeaderAndResources() throws Exception {
        for (boolean innFirst : List.of(false, true)) {
            Path source = directory.resolve("clues-" + innFirst);
            fixture(source, true);
            var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
            p.talkActor("elder", "elder_chat");
            p.repeatDialogue("elder", "npc_elder_default", "针线");
            assertEquals(TaskState.NOT_STARTED, task(p).state());
            assertNotDone(p, "M01", "q03_start", "q03_started");
            p.openInvestigation();
            p.door("exit_to_m01", "M01", "from_pharmacy");
            // Prior to the inquiry, the merchant has only normal dialogue.
            p.talkActor("merchant", "merchant_chat");
            assertNotDone(p, "M01", "q03_inquire", "q03_inquired");
            p.talkActor("net_mender", "q03_test_leader");
            var earlier = p.game.snapshot().leaderScopes();
            assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
            var silver = p.game.silver();
            var bag = p.game.bag();
            var held = List.copyOf(p.game.storyItems());

            var start = scene(p, "elder", "q03_start", "q03_started",
                new TilePosition(10, 12), new TilePosition(10, 13));
            assertTrue(start.stream().anyMatch(line -> line.contains("左边眉毛上有道疤")));
            assertTrue(start.stream().anyMatch(line -> line.contains("三年前出门谋生")));
            assertTrue(start.stream().noneMatch(line -> line.contains("欠") || line.contains("封信")));
            assertEquals(Direction.UP, p.game.runtime().facing("elder"));
            assertEquals(TaskState.ACTIVE, task(p).state());
            assertEquals("向村内来往商旅打听老人的儿子。", task(p).objective());
            assertEquals(earlier, p.game.snapshot().leaderScopes());
            p.repeatDialogue("elder", "npc_elder_default", "针线");

            if (innFirst) {
                innClue(p);
                porterClue(p);
            } else {
                porterClue(p);
                innClue(p);
            }
            p.flag("q03_porter_clue");
            p.flag("q03_innkeeper_clue");
            assertEquals(TaskState.ACTIVE, task(p).state());
            assertEquals(earlier, p.game.snapshot().leaderScopes());
            p.roundTrip(directory.resolve("clues-" + innFirst + ".sav"));
            p.flag("q03_porter_clue");
            p.flag("q03_innkeeper_clue");
            inquire(p);
            p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
            assertEquals(earlier, p.game.snapshot().leaderScopes());
            assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
            assertEquals(silver, p.game.silver());
            assertEquals(bag, p.game.bag());
            assertEquals(held, p.game.storyItems());
            p.roundTrip(directory.resolve("inquired-" + innFirst + ".sav"));
            p.flag("q03_inquired");
            assertEquals(earlier, p.game.snapshot().leaderScopes());
        }
    }

    @Test void directInquiryDoesNotRequireEitherClueAndDoesNotReopenThem() throws Exception {
        for (String clue : List.of("none", "porter", "innkeeper")) {
            Path source = directory.resolve("direct-" + clue);
            fixture(source, false);
            var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
            open(p);
            p.talkActor("elder", "q03_start");
            if (clue.equals("porter")) {
                porterClue(p);
            } else if (clue.equals("innkeeper")) {
                innClue(p);
            }
            inquire(p);
            assertEquals(clue.equals("porter"), p.game.runtime().progress().flag("q03_porter_clue"));
            assertEquals(clue.equals("innkeeper"), p.game.runtime().progress().flag("q03_innkeeper_clue"));
            p.talkActor("porter", "porter_chat");
            p.repeatDialogue("porter", "npc_porter_default", "搬完");
            p.door("inn_door", "M02", "player");
            p.repeatDialogue("innkeeper", "npc_innkeeper_after_interview", "旧仓房");
            assertEquals(clue.equals("innkeeper"), p.game.runtime().progress().flag("q03_innkeeper_clue"));
            p.door("exit_to_m01", "M01", "from_inn");
            p.talkActor("merchant", "merchant_chat");
            p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
            assertFalse(p.game.runtime().progress().flag("q03_letter_received"));
        }
    }

    @Test void actualCompanionDepartureBlocksEveryNewSceneAndRejoinResumes() throws Exception {
        Path source = directory.resolve("members");
        fixture(source, true);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.talkActor("aunt", "q03_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.talkActor("elder", "elder_chat");
        assertNotDone(p, "M01", "q03_start", "q03_started");
        p.talkActor("zhou", "q03_test_rejoin");
        p.talkActor("elder", "q03_start");
        p.talkActor("aunt", "q03_test_leave");
        p.talkActor("porter", "porter_chat");
        p.talkActor("merchant", "merchant_chat");
        assertNotDone(p, "M01", "q03_porter_clue", "q03_porter_clue");
        assertNotDone(p, "M01", "q03_inquire", "q03_inquired");
        p.door("inn_door", "M02", "player");
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_interview", "旧仓房");
        assertNotDone(p, "M02", "q03_innkeeper_clue", "q03_innkeeper_clue");
        p.roundTrip(directory.resolve("absent.sav"));
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.door("exit_to_m01", "M01", "from_inn");
        p.talkActor("zhou", "q03_test_rejoin");
        assertTrue(p.game.isActiveIdentity("char_b"));
        porterClue(p);
        innClue(p);
        inquire(p);
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(Set.of(), Set.copyOf(p.game.snapshot().leaderScopes()));
    }

    @Test void rejectedCommitDoesNotConsumeStartOrOverrideEarlierLeader() throws Exception {
        Path source = directory.resolve("rejected");
        fixture(source, true);
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        String guard = "map.M01.event.q03_start.action.22.expected=investigation_open:true";
        assertTrue(data.contains(guard));
        Files.writeString(chapter, data.replace(guard, guard.replace(":true", ":false")));
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.talkActor("net_mender", "q03_test_leader");
        var earlier = p.game.snapshot().leaderScopes();
        p.talkActor("elder", "q03_start");
        assertNotDone(p, "M01", "q03_start", "q03_started");
        assertEquals(TaskState.NOT_STARTED, task(p).state());
        assertTrue(p.game.runtime().history().stream().anyMatch(t -> "COMMIT_FLAGS".equals(t.actionType())
            && t.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.FAILED));
        assertEquals(earlier, p.game.snapshot().leaderScopes());
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertTrue(p.game.canSave());
    }

    @Test void productionStillDoesNotExposePartialFamilyLetterQuest() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertFalse(p.game.storyTasks().stream().anyMatch(view -> view.id().equals("q03")));
        open(p);
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        assertFalse(p.game.runtime().progress().flag("q03_started"));
    }

    private static void open(ChapterOnePlaythroughTest.Playthrough p) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
    }

    private static void porterClue(ChapterOnePlaythroughTest.Playthrough p) {
        var lines = scene(p, "porter", "q03_porter_clue", "q03_porter_clue",
            new TilePosition(5, 13), new TilePosition(5, 14));
        assertTrue(lines.stream().anyMatch(line -> line.contains("卸了几袋货")));
        assertTrue(lines.stream().noneMatch(line -> line.contains("欠") || line.contains("封信")));
        assertEquals(Direction.DOWN, p.game.runtime().facing("porter"));
    }

    private static void innClue(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("inn_door", "M02", "player");
        var lines = scene(p, "innkeeper", "q03_innkeeper_clue", "q03_innkeeper_clue",
            new TilePosition(17, 13), new TilePosition(18, 12));
        assertTrue(lines.stream().anyMatch(line -> line.contains("货卸在村西")));
        assertTrue(lines.stream().noneMatch(line -> line.contains("欠") || line.contains("封信")));
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_interview", "旧仓房");
        p.door("exit_to_m01", "M01", "from_inn");
    }

    private static void inquire(ChapterOnePlaythroughTest.Playthrough p) {
        var lines = scene(p, "merchant", "q03_inquire", "q03_inquired",
            new TilePosition(4, 11), new TilePosition(3, 11));
        assertTrue(lines.stream().anyMatch(line -> line.contains("欠了些钱")));
        assertTrue(lines.stream().anyMatch(line -> line.contains("临走又不让我送")));
        assertTrue(lines.contains("还在我这里。"));
        // This fixture has only the first mandatory step; final content extends the journal.
        assertEquals(TaskState.COMPLETE, task(p).state());
        assertFalse(p.game.runtime().progress().flag("q03_letter_received"));
    }

    private static List<String> scene(ChapterOnePlaythroughTest.Playthrough p, String actor,
                                      String event, String flag, TilePosition player, TilePosition companion) {
        var earlier = p.game.snapshot().leaderScopes();
        var lines = new ArrayList<String>();
        String map = p.map();
        p.interactActor(actor);
        p.expectEvent(event);
        p.drain(runtime -> {
            assertFalse(runtime.progress().flag(flag));
            assertFalse(runtime.progress().completedOnce().contains(new EventKey(map, event)));
            if (runtime.dialogue() != null) {
                String line = runtime.dialogue().text();
                if (!lines.contains(line)) {
                    lines.add(line);
                }
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                assertEquals(player, runtime.movement().position("player"));
                assertEquals(companion, runtime.movement().position("liuqinghe"));
                if (line.equals("小兄弟，你是从外头来的吧？")) {
                    assertEquals(Direction.LEFT, runtime.facing("elder"));
                }
                if (line.startsWith("听他说是从外头来的")) {
                    assertEquals(Direction.DOWN, runtime.facing("player"));
                    assertEquals(Direction.DOWN, runtime.facing("porter"));
                }
                if (line.equals("您在等他？")) {
                    assertEquals(Direction.UP, runtime.facing("elder"));
                }
            }
        });
        assertFalse(lines.isEmpty());
        p.flag(flag);
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey(map, event)));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(earlier, p.game.snapshot().leaderScopes());
        return lines;
    }

    private static void assertNotDone(ChapterOnePlaythroughTest.Playthrough p, String map,
                                      String event, String flag) {
        assertFalse(p.game.runtime().progress().flag(flag));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey(map, event)));
    }

    private static com.valuetodays.rpgnext.core.content.StoryJournal.TaskView task(
        ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyTasks().stream().filter(view -> view.id().equals("q03")).findFirst().orElseThrow();
    }

    static void fixture(Path source, boolean controls) throws Exception {
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        data = addToList(data, "map.M01.events", "q03_start,q03_porter_clue,q03_inquire");
        data = addToList(data, "map.M02.events", "q03_innkeeper_clue");
        data = addToList(data, "story.tasks", "q03");
        String delta = resource("chapter-additions.properties");
        if (controls) {
            data = addToList(data, "map.M01.events", "q03_test_leader,q03_test_leave,q03_test_rejoin");
            delta += "\n" + CONTROLS;
        }
        Files.writeString(chapter, data.stripTrailing() + "\n\n" + delta);
    }

    private static String addToList(String data, String key, String extra) {
        var matches = data.lines().filter(line -> line.startsWith(key + "=")).toList();
        assertEquals(1, matches.size(), key);
        String line = matches.getFirst();
        return data.replace(line, line + "," + extra);
    }

    private static String resource(String name) throws IOException {
        try (var input = FamilyLetterQuestContentTest.class.getResourceAsStream("/q03/" + name)) {
            assertNotNull(input, name);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
