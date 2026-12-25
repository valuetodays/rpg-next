package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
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

/** F04.07: formal external data, existing production map geometry and actual player input. */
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
            p.enterElderHome();
            p.talkActor("elder", "elder_chat");
            p.repeatDialogue("elder", "npc_elder_default", "针线");
            p.leaveElderHome();
            assertEquals(TaskState.NOT_STARTED, task(p).state());
            assertNotDone(p, "M08", "q03_start", "q03_started");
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

            p.enterElderHome();
            var start = scene(p, "elder", "q03_start", "q03_started",
                new TilePosition(4, 4), new TilePosition(3, 4));
            assertTrue(start.stream().anyMatch(line -> line.contains("左边眉毛上有道疤")));
            assertTrue(start.stream().anyMatch(line -> line.contains("三年前出门谋生")));
            assertTrue(start.stream().noneMatch(line -> line.contains("欠") || line.contains("封信")));
            assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
            assertEquals(Direction.DOWN, p.game.snapshot().world().worldNpcs().get("char_g").facing());
            p.leaveElderHome();
            assertEquals(new TilePosition(10, 7), p.game.runtime().movement().position("elder"));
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
            p.startFamily();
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
        p.enterElderHome();
        p.talkActor("elder", "elder_chat");
        assertNotDone(p, "M08", "q03_start", "q03_started");
        p.leaveElderHome();
        p.talkActor("zhou", "q03_test_rejoin");
        p.startFamily();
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
        String guard = "map.M08.event.q03_start.action.24.expected=investigation_open:true";
        assertTrue(data.contains(guard));
        Files.writeString(chapter, data.replace(guard, guard.replace(":true", ":false")));
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.talkActor("net_mender", "q03_test_leader");
        var earlier = p.game.snapshot().leaderScopes();
        p.enterElderHome();
        p.talkActor("elder", "q03_start");
        assertEquals(new TilePosition(1, 3), p.game.runtime().movement().position("elder"));
        assertNotDone(p, "M08", "q03_start", "q03_started");
        assertEquals(TaskState.NOT_STARTED, task(p).state());
        assertTrue(p.game.runtime().history().stream().anyMatch(t -> "NPC_CROSS_COMMIT".equals(t.actionType())
            && t.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.FAILED));
        assertEquals(earlier, p.game.snapshot().leaderScopes());
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertTrue(p.game.canSave());
    }

    @Test void productionExposesCompleteFamilyLetterQuestOnlyAfterInvestigation() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        assertEquals(TaskState.NOT_STARTED, task(p).state());
        assertFalse(hasLetter(p));
        p.enterElderHome();
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        assertNotDone(p, "M08", "q03_start", "q03_started");
        p.leaveElderHome();
        open(p);
        p.startFamily();
        p.flag("q03_started");
        assertEquals(TaskState.ACTIVE, task(p).state());
    }

    @Test void acceptFromEveryLegalApproachKeepsEarlierScopeAndPersistsLetterAcrossMaps() throws Exception {
        for (Direction facing : List.of(Direction.RIGHT, Direction.LEFT, Direction.UP)) {
            Path source = directory.resolve("accept-" + facing);
            fixture(source, true);
            var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
            open(p);
            p.talkActor("net_mender", "q03_test_leader");
            var previous = p.game.snapshot().leaderScopes();
            p.startFamily();
            inquire(p);
            p.roundTrip(directory.resolve("before-accept-" + facing + ".sav"));
            var held = List.copyOf(p.game.storyItems());
            var bag = p.game.bag();
            var silver = p.game.silver();
            p.interactActorFrom("merchant", facing);
            p.expectEvent("q03_accept");
            var lines = new ArrayList<String>();
            var lookedEast = new boolean[1];
            p.drain(runtime -> {
                assertFalse(hasLetter(p));
                assertNotDone(p, "M01", "q03_accept", "q03_letter_received");
                assertFalse(p.game.canSave());
                if (runtime.facing("merchant") == Direction.RIGHT) {
                    lookedEast[0] = true;
                }
                if (runtime.dialogue() != null) {
                    String line = runtime.dialogue().text();
                    if (!lines.contains(line)) {
                        lines.add(line);
                    }
                    assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                    assertEquals(new TilePosition(3, 12), p.player());
                    assertEquals(new TilePosition(3, 11), runtime.movement().position("liuqinghe"));
                    if (line.startsWith("他既然不愿")) {
                        assertEquals(Direction.UP, runtime.facing("liuqinghe"));
                    }
                    if (line.equals("他为什么不愿意？")) {
                        assertEquals(Direction.DOWN, runtime.facing("player"));
                    }
                    if (line.startsWith("有些事情")) {
                        assertEquals(Direction.RIGHT, runtime.facing("player"));
                    }
                    if (line.equals("那……你替我交给他吧。")) {
                        assertEquals(Direction.LEFT, runtime.facing("merchant"));
                    }
                }
            });
            assertTrue(lookedEast[0]);
            assertEquals(List.of("那封信，您还打算留着？",
                "他既然不愿让父亲知道，我们替他做这个决定，合适吗？", "他为什么不愿意？",
                "大概是怕父亲担心吧。", "那他三年没有音信，他父亲就不担心了？",
                "有些事情，知道了，反倒比不知道好受些。", "可我答应过他，不把信送出去。",
                "那你为什么一直留着这封信？", "这……", "我总想着，兴许哪天他想通了，还会来找我要。",
                "你下次见到他，就告诉他，是我执意要送的。", "你又不认识他，何苦担这个埋怨？",
                "总得有人去做。", "那……你替我交给他吧。"), lines);
            p.flag("q03_letter_received");
            assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q03_accept")));
            assertFalse(p.game.runtime().progress().flag("q03_delivered"));
            assertFalse(p.game.runtime().progress().flag("q03_completed"));
            assertEquals(TaskState.ACTIVE, task(p).state());
            assertEquals("把家书送给老人。", task(p).objective());
            assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q03_letter")).count());
            assertEquals(held, p.game.storyItems().stream().filter(item -> !item.id().equals("q03_letter")).toList());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            var expected = new ArrayList<>(previous);
            expected.add(new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope("chapter01.q03.delivery", "char_a"));
            assertEquals(expected, p.game.snapshot().leaderScopes());
            assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
            p.talkActor("merchant", "merchant_chat");
            p.repeatDialogue("merchant", "npc_q03_merchant_waiting", "信就托付给你们了");
            p.door("inn_door", "M02", "player");
            p.roundTrip(directory.resolve("held-" + facing + ".sav"));
            p.door("exit_to_m01", "M01", "from_inn");
            assertEquals(expected, p.game.snapshot().leaderScopes());
            assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
            assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q03_letter")).count());
            assertEquals(silver, p.game.silver());
            assertEquals(bag, p.game.bag());
        }
    }

    @Test void acceptChecksActualPartyAtEachInteraction() throws Exception {
        Path source = directory.resolve("accept-members");
        fixture(source, true);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.startFamily();
        inquire(p);
        p.talkActor("aunt", "q03_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.talkActor("merchant", "merchant_chat");
        p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
        assertNotDone(p, "M01", "q03_accept", "q03_letter_received");
        assertFalse(hasLetter(p));
        p.roundTrip(directory.resolve("accept-absent.sav"));
        p.talkActor("zhou", "q03_test_rejoin");
        p.talkActor("merchant", "q03_accept");
        assertTrue(hasLetter(p));
        p.talkActor("aunt", "q03_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        assertTrue(hasLetter(p));
        p.talkActor("zhou", "q03_test_rejoin");
        p.repeatDialogue("merchant", "npc_q03_merchant_waiting", "信就托付给你们了");
        assertEquals(1L, p.game.storyItems().stream().filter(item -> item.id().equals("q03_letter")).count());
    }

    @Test void cancelledOrRejectedAcceptRollsBackLongScopeAndDoesNotAcquireLetter() throws Exception {
        for (boolean cancel : List.of(true, false)) {
            Path source = directory.resolve("accept-interrupt-" + cancel);
            fixture(source, true);
            var manifest = StoryContentBundle.load(source).manifest();
            Path chapter = source.resolve(manifest.chapter());
            String data = Files.readString(chapter);
            String prefix = "map.M01.event.q03_accept.";
            if (cancel) {
                // Test-only cancellation after setting the delivery scope, before committing facts.
                data = data.replace(prefix + "actions=32", prefix + "actions=33")
                    .replace(prefix + "action.32.", prefix + "action.33.")
                    .replace(prefix + "action.33.type=COMMIT_FLAGS",
                        prefix + "action.32.type=CONFIRM\n" + prefix + "action.32.prompt=测试取消？\n"
                            + prefix + "action.33.type=COMMIT_FLAGS");
            } else {
                String guard = prefix + "action.32.expected=investigation_open:true";
                assertTrue(data.contains(guard));
                data = data.replace(guard, guard.replace(":true", ":false"));
            }
            Files.writeString(chapter, data);
            var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
            open(p);
            p.talkActor("net_mender", "q03_test_leader");
            p.startFamily();
            inquire(p);
            var previous = p.game.snapshot().leaderScopes();
            var held = List.copyOf(p.game.storyItems());
            var silver = p.game.silver();
            var bag = p.game.bag();
            p.interactActor("merchant");
            p.expectEvent("q03_accept");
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
                assertTrue(p.game.runtime().history().stream().anyMatch(t -> "COMMIT_FLAGS".equals(t.actionType())
                    && t.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.FAILED));
            }
            assertNull(p.game.runtime().activeEvent());
            assertTrue(p.game.canSave());
            assertNotDone(p, "M01", "q03_accept", "q03_letter_received");
            assertEquals(TaskState.ACTIVE, task(p).state());
            assertEquals(previous, p.game.snapshot().leaderScopes());
            assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
            assertEquals(held, p.game.storyItems());
            assertEquals(silver, p.game.silver());
            assertEquals(bag, p.game.bag());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            p.roundTrip(directory.resolve("accept-interrupted-" + cancel + ".sav"));
            assertNotDone(p, "M01", "q03_accept", "q03_letter_received");
            assertEquals(previous, p.game.snapshot().leaderScopes());
        }
    }


    @Test void deliverFromEveryLegalApproachReleasesLetterAndOnlyOwnScopes() throws Exception {
        for (Direction facing : List.of(Direction.RIGHT, Direction.LEFT, Direction.UP, Direction.DOWN)) {
            Path source = directory.resolve("deliver-" + facing);
            fixture(source, true);
            var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
            open(p);
            p.talkActor("net_mender", "q03_test_leader");
            var previous = p.game.snapshot().leaderScopes();
            p.startFamily();
            inquire(p);
            // Knowing about the letter is insufficient to deliver it.
            p.repeatDialogue("elder", "npc_elder_default", "针线");
            assertNotDone(p, "M01", "q03_deliver", "q03_delivered");
            p.talkActor("merchant", "q03_accept");
            assertTrue(hasLetter(p));
            // Exercise a still-valid unrelated scope newly selected after acceptance as well.
            if (facing == Direction.DOWN) {
                p.talkActor("net_mender", "q03_test_leader");
            }
            var held = List.copyOf(p.game.storyItems());
            var silver = p.game.silver();
            var bag = p.game.bag();
            p.door("inn_door", "M02", "player");
            p.roundTrip(directory.resolve("before-deliver-" + facing + ".sav"));
            p.door("exit_to_m01", "M01", "from_inn");
            var lines = new ArrayList<String>();
            var route = new ArrayList<TilePosition>();
            var pauseFrames = new int[35];
            p.interactActorFrom("elder", facing);
            p.expectEvent("q03_deliver");
            p.drain(runtime -> {
                boolean crossed = runtime.progress().flag("q03_delivered");
                assertEquals(crossed, runtime.progress().flag("q03_completed"));
                assertEquals(!crossed, hasLetter(p));
                assertFalse(runtime.progress().completedOnce().contains(new EventKey("M01", "q03_deliver")));
                assertFalse(p.game.canSave());
                TilePosition elder = runtime.movement().positions().get("elder");
                if (crossed) {
                    assertNull(elder);
                } else {
                    assertNotNull(elder);
                    if (route.isEmpty() || !route.getLast().equals(elder)) {
                        route.add(elder);
                    }
                }
                var active = runtime.activeEvent();
                if (active != null && active.phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.TIMED_WAIT) {
                    pauseFrames[active.actionIndex()]++;
                }
                if (runtime.dialogue() != null) {
                    String line = runtime.dialogue().text();
                    if (!lines.contains(line)) {
                        lines.add(line);
                    }
                    assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                    assertEquals(new TilePosition(10, 6), p.player());
                    assertEquals(new TilePosition(11, 6), runtime.movement().position("liuqinghe"));
                    if (lines.size() <= 5) {
                        assertFalse(crossed);
                        assertEquals(new TilePosition(10, 7), elder);
                        assertEquals(Direction.UP, runtime.facing("player"));
                        assertEquals(Direction.LEFT, runtime.facing("liuqinghe"));
                        assertEquals(Direction.DOWN, runtime.facing("elder"));
                    } else {
                        assertTrue(crossed);
                        assertNull(elder);
                        assertTrue(runtime.locked("player"));
                        if (lines.size() == 6) {
                            assertTrue(runtime.history().stream().anyMatch(trace ->
                                trace.eventId().equals("q03_deliver") && trace.actionIndex() == 16
                                    && "MOVE".equals(trace.actionType())
                                    && trace.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.SUCCESS));
                            assertTrue(runtime.history().stream().anyMatch(trace ->
                                trace.eventId().equals("q03_deliver") && trace.actionIndex() == 17
                                    && "NPC_CROSS_COMMIT".equals(trace.actionType())
                                    && trace.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.SUCCESS));
                        }
                        assertEquals(lines.size() >= 10 ? Direction.RIGHT : Direction.UP, runtime.facing("player"));
                        assertEquals(lines.size() <= 7 || lines.size() == 11 ? Direction.LEFT : Direction.UP,
                            runtime.facing("liuqinghe"));
                    }
                }
            });
            assertEquals(List.of("老人家，我们遇见了一个同您儿子一道做过生意的人。他说，这是您儿子写给您的信。",
                "这孩子……打小就这样。", "摔了一跤，明明疼得厉害，偏要说不疼。",
                "欠了钱，慢慢还就是了。", "家里又不是没他的床。",
                "若是他日后知道了，怪你多事呢？", "那便让他怪吧。",
                "他大概是想等攒够了银子，再风风光光地回来吧。", "还债是得攒够银子。",
                "可回家，哪用得着那么多银子？", "也是。"), lines);
            // The final passage tile may be committed and crossed in the same scheduler update;
            // the successful third MOVE and crossing traces above prove that the exact exit was reached.
            assertEquals(List.of(new TilePosition(10, 7), new TilePosition(10, 8),
                new TilePosition(10, 9)), route.subList(0, 3));
            assertTrue(route.size() == 3 || route.equals(List.of(new TilePosition(10, 7),
                new TilePosition(10, 8), new TilePosition(10, 9), new TilePosition(10, 10))));
            // Playthrough updates in 0.01-second logical frames; allow a few boundary frames.
            assertTrue(pauseFrames[20] >= 45 && pauseFrames[20] <= 52);
            assertTrue(pauseFrames[23] >= 25 && pauseFrames[23] <= 32);
            assertTrue(pauseFrames[27] >= 25 && pauseFrames[27] <= 32);
            assertTrue(pauseFrames[30] >= 45 && pauseFrames[30] <= 52);
            var returned = p.game.snapshot().world().worldNpcs().get("char_g");
            assertEquals("M08", returned.mapId());
            assertEquals(new TilePosition(1, 3), returned.tile());
            assertEquals(Direction.RIGHT, returned.facing());
            assertDelivered(p);
            assertEquals(previous, p.game.snapshot().leaderScopes());
            assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
            assertEquals(held.stream().filter(item -> !item.id().equals("q03_letter")).toList(), p.game.storyItems());
            assertEquals(silver, p.game.silver());
            assertEquals(bag, p.game.bag());
            p.enterElderHome();
            p.talkActor("elder", "elder_chat");
            p.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
            p.leaveElderHome();
            p.talkActor("merchant", "q03_merchant_report");
            p.flag("q03_merchant_informed");
            p.talkActor("merchant", "merchant_chat");
            p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
            p.roundTrip(directory.resolve("delivered-" + facing + ".sav"));
            assertDelivered(p);
            assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
            assertEquals(previous, p.game.snapshot().leaderScopes());
            p.door("inn_door", "M02", "player");
            p.door("exit_to_m01", "M01", "from_inn");
            assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
            p.enterElderHome();
            assertEquals(new TilePosition(4, 3), p.game.runtime().movement().position("elder"));
            assertDelivered(p);
            p.leaveElderHome();
        }
    }

    @Test void deliverRequiresCurrentPartyAndCanResumeWithoutDeliveryScope() throws Exception {
        Path source = directory.resolve("deliver-members");
        fixture(source, true);
        // Reuse the test control to release only the delivery scope before attempting E,
        // exercising the documented no-op restore of an absent scope.
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        String control = "map.M01.event.q03_test_leader.action.2.";
        String old = control + "type=SET_MAP_LEADER\n" + control + "scope=fixture.q03.previous\n"
            + control + "target=char_b";
        assertTrue(data.contains(old));
        data = data.replace(old, control + "type=RESTORE_MAP_LEADER\n" + control + "scope=chapter01.q03.delivery");
        Files.writeString(chapter, data);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.startFamily();
        inquire(p);
        p.talkActor("merchant", "q03_accept");
        p.talkActor("aunt", "q03_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        assertNotDone(p, "M01", "q03_deliver", "q03_delivered");
        assertFalse(p.game.runtime().progress().flag("q03_completed"));
        assertTrue(hasLetter(p));
        p.roundTrip(directory.resolve("deliver-absent.sav"));
        p.talkActor("zhou", "q03_test_rejoin");
        p.talkActor("net_mender", "q03_test_leader");
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.talkActor("elder", "q03_deliver");
        assertDelivered(p);
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
    }

    @Test void cancelledOrRejectedDeliveryPreservesLetterAndPriorScopes() throws Exception {
        for (boolean cancel : List.of(true, false)) {
            Path source = directory.resolve("deliver-interrupt-" + cancel);
            fixture(source, true);
            var manifest = StoryContentBundle.load(source).manifest();
            Path chapter = source.resolve(manifest.chapter());
            String data = Files.readString(chapter);
            String prefix = "map.M01.event.q03_deliver.";
            if (cancel) {
                // Only in this test copy: cancel after walking, before atomic commit and private dialogue.
                data = data.replace(prefix + "actions=35", prefix + "actions=36");
                for (int action = 35; action >= 18; action--) {
                    data = data.replace(prefix + "action." + action + ".", prefix + "action." + (action + 1) + ".");
                }
                data = data.replace(prefix + "action.19.type=NPC_CROSS_COMMIT",
                    prefix + "action.18.type=CONFIRM\n" + prefix + "action.18.prompt=测试取消？\n"
                        + prefix + "action.19.type=NPC_CROSS_COMMIT");
            } else {
                String guard = prefix + "action.18.expected=investigation_open:true";
                assertTrue(data.contains(guard));
                data = data.replace(guard, guard.replace(":true", ":false"));
            }
            Files.writeString(chapter, data);
            var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
            open(p);
            p.talkActor("net_mender", "q03_test_leader");
            p.startFamily();
            inquire(p);
            p.talkActor("merchant", "q03_accept");
            var previous = p.game.snapshot().leaderScopes();
            var held = List.copyOf(p.game.storyItems());
            var silver = p.game.silver();
            var bag = p.game.bag();
            p.interactActor("elder");
            p.expectEvent("q03_deliver");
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
            assertNotDone(p, "M01", "q03_deliver", "q03_delivered");
            assertFalse(p.game.runtime().progress().flag("q03_completed"));
            assertEquals(TaskState.ACTIVE, task(p).state());
            assertEquals(previous, p.game.snapshot().leaderScopes());
            assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
            assertEquals(held, p.game.storyItems());
            assertEquals(silver, p.game.silver());
            assertEquals(bag, p.game.bag());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            assertEquals(new TilePosition(10, 10), p.game.runtime().movement().position("elder"));
            p.roundTrip(directory.resolve("deliver-interrupted-" + cancel + ".sav"));
            assertNotDone(p, "M01", "q03_deliver", "q03_delivered");
            assertTrue(hasLetter(p));
            assertEquals(previous, p.game.snapshot().leaderScopes());
            assertEquals(new TilePosition(10, 10), p.game.runtime().movement().position("elder"));
            // A second actual interaction at the displaced tile must re-anchor him first.
            p.interactActor("elder");
            p.expectEvent("q03_deliver");
            var sawReadAtAnchor = new boolean[1];
            p.drain(runtime -> {
                if (runtime.dialogue() != null && runtime.dialogue().text().startsWith("老人家，我们遇见了")) {
                    assertEquals(new TilePosition(10, 7), runtime.movement().position("elder"));
                    sawReadAtAnchor[0] = true;
                }
            });
            assertTrue(sawReadAtAnchor[0]);
            if (cancel) {
                // The driver confirms the injected choice on retry.
                assertDelivered(p);
            } else {
                assertNotDone(p, "M01", "q03_deliver", "q03_delivered");
                assertTrue(hasLetter(p));
                assertEquals(previous, p.game.snapshot().leaderScopes());
            }
        }
    }


    @Test void blockedDeparturePreservesLetterAndCommittedWorldNpcPosition() throws Exception {
        Path source = directory.resolve("deliver-blocked-departure");
        fixture(source, true);
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        // Test-only blocking actor: keep the actual departure route and obstruct its second step.
        String anchor = "map.M01.event.q03_deliver.action.4.targets=11,6";
        assertTrue(data.contains(anchor));
        Files.writeString(chapter, data.replace(anchor, "map.M01.event.q03_deliver.action.4.targets=10,9"));
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.talkActor("net_mender", "q03_test_leader");
        p.startFamily();
        inquire(p);
        p.talkActor("merchant", "q03_accept");
        var previous = p.game.snapshot().leaderScopes();
        var held = List.copyOf(p.game.storyItems());
        var silver = p.game.silver();
        var bag = p.game.bag();
        p.talkActor("elder", "q03_deliver");
        assertNotDone(p, "M01", "q03_deliver", "q03_delivered");
        assertFalse(p.game.runtime().progress().flag("q03_completed"));
        assertEquals(new TilePosition(10, 8), p.game.runtime().movement().position("elder"));
        assertTrue(p.game.runtime().history().stream().anyMatch(t -> "MOVE".equals(t.actionType())
            && t.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.FAILED));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(held, p.game.storyItems());
        assertEquals(previous, p.game.snapshot().leaderScopes());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        p.roundTrip(directory.resolve("blocked-departure.sav"));
        assertEquals(new TilePosition(10, 8), p.game.runtime().movement().position("elder"));
        assertTrue(hasLetter(p));
    }

    @Test void optionalReportUsesActualPartyAndPersistsIndependentlyOfCompletion() throws Exception {
        Path source = directory.resolve("report");
        fixture(source, true);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        open(p);
        p.talkActor("net_mender", "q03_test_leader");
        p.startFamily();
        inquire(p);
        p.talkActor("merchant", "q03_accept");
        p.talkActor("elder", "q03_deliver");
        assertDelivered(p);
        assertNotDone(p, "M01", "q03_merchant_report", "q03_merchant_informed");
        p.talkActor("aunt", "q03_test_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        // Preserve the original priority-50 daily conversation before the repeatable stage hint.
        p.enterElderHome();
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
        p.leaveElderHome();
        p.talkActor("merchant", "merchant_chat");
        p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
        assertNotDone(p, "M01", "q03_merchant_report", "q03_merchant_informed");
        p.roundTrip(directory.resolve("report-absent.sav"));
        p.talkActor("zhou", "q03_test_rejoin");
        var earlier = p.game.snapshot().leaderScopes();
        var bag = p.game.bag();
        var silver = p.game.silver();
        var items = List.copyOf(p.game.storyItems());
        var lines = new ArrayList<String>();
        p.interactActor("merchant");
        p.expectEvent("q03_merchant_report");
        p.drain(runtime -> {
            assertNotDone(p, "M01", "q03_merchant_report", "q03_merchant_informed");
            if (runtime.dialogue() != null) {
                String line = runtime.dialogue().text();
                if (!lines.contains(line)) {
                    lines.add(line);
                }
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
            }
        });
        assertEquals(List.of("那封信……交到他爹手上了？", "交到他手上了。"), lines);
        p.flag("q03_merchant_informed");
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q03_merchant_report")));
        assertEquals(earlier, p.game.snapshot().leaderScopes());
        assertEquals(bag, p.game.bag());
        assertEquals(silver, p.game.silver());
        assertEquals(items, p.game.storyItems());
        p.roundTrip(directory.resolve("report-done.sav"));
        assertDelivered(p);
        p.flag("q03_merchant_informed");
        p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
        p.enterElderHome();
        p.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
        p.leaveElderHome();
    }

    private static void assertDelivered(ChapterOnePlaythroughTest.Playthrough p) {
        p.flag("q03_letter_received");
        p.flag("q03_delivered");
        p.flag("q03_completed");
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q03_deliver")));
        assertFalse(hasLetter(p));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(TaskState.COMPLETE, task(p).state());
        assertEquals("M08", p.game.snapshot().world().worldNpcs().get("char_g").mapId());
        if (p.map().equals("M01")) {
            assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
        }
    }

    private static boolean hasLetter(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyItems().stream().anyMatch(item -> item.id().equals("q03_letter"));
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
            new TilePosition(3, 12), new TilePosition(3, 11));
        assertTrue(lines.stream().anyMatch(line -> line.contains("欠了些钱")));
        assertTrue(lines.stream().anyMatch(line -> line.contains("临走又不让我送")));
        assertTrue(lines.contains("还在我这里。"));
        assertEquals(TaskState.ACTIVE, task(p).state());
        assertEquals("再与商人交谈。", task(p).objective());
        assertFalse(hasLetter(p));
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
                    assertEquals(Direction.UP, runtime.facing("elder"));
                }
                if (line.startsWith("听他说是从外头来的")) {
                    assertEquals(Direction.DOWN, runtime.facing("player"));
                    assertEquals(Direction.DOWN, runtime.facing("porter"));
                }
                if (line.equals("您在等他？")) {
                    assertEquals(Direction.RIGHT, runtime.facing("elder"));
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
        if (!controls) {
            return;
        }
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        data = addToList(data, "map.M01.events", "q03_test_leader,q03_test_leave,q03_test_rejoin");
        Files.writeString(chapter, data.stripTrailing() + "\n\n" + CONTROLS);
    }

    private static String addToList(String data, String key, String extra) {
        var matches = data.lines().filter(line -> line.startsWith(key + "=")).toList();
        assertEquals(1, matches.size(), key);
        String line = matches.getFirst();
        return data.replace(line, line + "," + extra);
    }

}
