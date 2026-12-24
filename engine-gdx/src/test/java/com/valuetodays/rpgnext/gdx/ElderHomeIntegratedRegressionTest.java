package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSave.LeaderScope;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F08.03: real v9 export, input-driven Q03 with the real Q02 guide and disk saves. */
class ElderHomeIntegratedRegressionTest {
    @TempDir Path directory;
    private static final TilePosition HOME = new TilePosition(4, 3);
    private static final TilePosition WAITING = new TilePosition(10, 7);
    private static final LeaderScope GUIDE = new LeaderScope("chapter01.q02.guide", "char_b");
    private static final LeaderScope DELIVERY = new LeaderScope("chapter01.q03.delivery", "char_a");
    private static final List<String> START_LINES = List.of(
        "小兄弟，你是从外头来的吧？", "是。", "那你可曾见过一个姓周的年轻人？左边眉毛上有道疤。",
        "不曾见过。", "哦……那便算了。", "您在等他？", "是我儿子。三年前出门谋生，到今日也没个音信。",
        "我们替您打听打听。", "若真遇见他，捎个话回来就好。");
    private static final EventKey START = new EventKey("M08", "q03_start");
    private static final EventKey DELIVERY_EVENT = new EventKey("M01", "q03_deliver");

    @Test void everyIndoorApproachStartsTheSameSceneWithActualGuideAndUniqueElder() throws Exception {
        var bundle = exported("approaches");
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        elder(p, "M08", HOME);
        p.enterElderHome();
        elder(p, "M08", HOME);
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        assertEquals(TaskState.NOT_STARTED, task(p));
        p.leaveElderHome();
        elder(p, "M08", HOME);
        openWithGuide(p);
        p.enterElderHome();
        var checkpoint = directory.resolve("before-indoor-start.sav");
        p.roundTrip(checkpoint);
        var baseline = p.game.snapshot();
        var items = itemIds(p);

        for (Direction approach : Direction.values()) {
            var trial = new ChapterOnePlaythroughTest.Playthrough(bundle);
            trial.game.restore(SaveFile.read(checkpoint));
            trial.speed();
            assertEquals(baseline, trial.game.snapshot());
            elder(trial, "M08", HOME);
            scopes(trial, List.of(GUIDE), "char_b");
            trial.interactActorFrom("elder", approach);
            trial.expectEvent("q03_start");
            var lines = new ArrayList<String>();
            trial.drain(runtime -> {
                assertEquals("M08", runtime.map().id());
                assertFalse(runtime.progress().flag("q03_started"));
                assertFalse(runtime.progress().completedOnce().contains(START));
                assertFalse(trial.game.canSave());
                if (runtime.dialogue() != null) {
                    String line = runtime.dialogue().text();
                    if (!lines.contains(line)) {
                        lines.add(line);
                    }
                    assertEquals("char_a", trial.game.mapLeaderIdentity().orElseThrow());
                    assertEquals(new TilePosition(4, 4), trial.player());
                    assertEquals(new TilePosition(3, 4), runtime.movement().position("liuqinghe"));
                    assertEquals(HOME, runtime.movement().position("elder"));
                }
            });
            assertEquals(START_LINES, lines, approach.toString());
            trial.flag("q03_started");
            assertTrue(trial.game.runtime().progress().completedOnce().contains(START));
            assertFalse(trial.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q03_start")));
            assertEquals(TaskState.ACTIVE, task(trial));
            elder(trial, "M01", new TilePosition(10, 8));
            scopes(trial, List.of(GUIDE), "char_b");
            resources(baseline, trial);
            assertEquals(items, itemIds(trial));
            trial.roundTrip(directory.resolve("departed-" + approach + ".sav"));
            trial.leaveElderHome();
            elder(trial, "M01", WAITING);
            trial.repeatDialogue("elder", "npc_elder_default", "针线");
            trial.enterElderHome();
            elder(trial, "M01", WAITING);
            trial.roundTrip(directory.resolve("empty-" + approach + ".sav"));
            trial.leaveElderHome();
            elder(trial, "M01", WAITING);
            scopes(trial, List.of(GUIDE), "char_b");
            assertEquals(items, itemIds(trial));
        }
    }

    @Test void heldLetterSurvivesActualDetoursAndReturnHomeWithoutRewardOrScopeLeak() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(exported("detours"));
        openWithGuide(p);
        p.startFamily();
        p.talkActor("porter", "q03_porter_clue");
        p.door("inn_door", "M02", "player");
        p.talkActor("innkeeper", "q03_innkeeper_clue");
        p.door("exit_to_m01", "M01", "from_inn");
        p.talkActor("merchant", "q03_inquire");
        var beforeLetter = itemIds(p);
        var before = p.game.snapshot();
        String mainGoal = p.game.objective();
        p.talkActor("merchant", "q03_accept");
        p.talkActor("merchant", "merchant_chat");
        p.repeatDialogue("merchant", "npc_q03_merchant_waiting", "信就托付给你们了");
        var held = itemIds(p);
        assertEquals(1L, held.stream().filter("q03_letter"::equals).count());
        assertEquals(beforeLetter, held.stream().filter(id -> !id.equals("q03_letter")).toList());
        held(p, before, held, mainGoal);
        p.enterElderHome();
        elder(p, "M01", WAITING);
        checkpointHeld(p, before, held, mainGoal, "held-empty-home");
        p.leaveElderHome();
        elder(p, "M01", WAITING);

        p.door("inn_door", "M02", "player");
        checkpointHeld(p, before, held, mainGoal, "held-inn");
        p.door("exit_to_kitchen", "M07", "player");
        elder(p, "M01", WAITING);
        checkpointHeld(p, before, held, mainGoal, "held-kitchen");
        p.door("exit_to_inn", "M02", "from_kitchen");
        p.door("exit_to_m01", "M01", "from_inn");
        p.door("pharmacy_door", "M03", "player");
        checkpointHeld(p, before, held, mainGoal, "held-pharmacy");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        checkpointHeld(p, before, held, mainGoal, "held-east-bank");
        p.door("west_exit", "M01", "from_m04");
        p.settleElder(WAITING);
        held(p, before, held, mainGoal);

        p.talkActor("elder", "q03_deliver");
        p.flag("q03_delivered");
        p.flag("q03_completed");
        assertTrue(p.game.runtime().progress().completedOnce().contains(DELIVERY_EVENT));
        assertFalse(p.game.runtime().progress().flag("q03_merchant_informed"));
        assertEquals(TaskState.COMPLETE, task(p));
        assertEquals(beforeLetter, itemIds(p));
        scopes(p, List.of(GUIDE), "char_b");
        resources(before, p);
        elder(p, "M08", new TilePosition(1, 3));
        p.roundTrip(directory.resolve("delivered-outside.sav"));

        p.enterElderHome();
        elder(p, "M08", HOME);
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
        p.roundTrip(directory.resolve("returned-home.sav"));
        p.leaveElderHome();
        elder(p, "M08", HOME);
        p.talkActor("merchant", "q03_merchant_report");
        p.flag("q03_merchant_informed");
        p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
        p.roundTrip(directory.resolve("reported.sav"));
        assertEquals(TaskState.COMPLETE, task(p));
        assertEquals(beforeLetter, itemIds(p));
        scopes(p, List.of(GUIDE), "char_b");
        resources(before, p);
        assertEquals(mainGoal, p.game.objective());
        elder(p, "M08", HOME);
    }

    private StoryContentBundle exported(String name) throws Exception {
        Path root = directory.resolve(name);
        StoryContentBundle.exportBundled(root);
        return StoryContentBundle.load(root);
    }

    private static void openWithGuide(ChapterOnePlaythroughTest.Playthrough p) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        scopes(p, List.of(GUIDE), "char_b");
    }

    private void checkpointHeld(ChapterOnePlaythroughTest.Playthrough p, GameSave before,
                                List<String> items, String mainGoal, String name) throws Exception {
        elder(p, "M01", WAITING);
        held(p, before, items, mainGoal);
        p.roundTrip(directory.resolve(name + ".sav"));
        elder(p, "M01", WAITING);
        held(p, before, items, mainGoal);
    }

    private static void held(ChapterOnePlaythroughTest.Playthrough p, GameSave before,
                             List<String> items, String mainGoal) {
        p.flag("q03_started");
        p.flag("q03_porter_clue");
        p.flag("q03_innkeeper_clue");
        p.flag("q03_inquired");
        p.flag("q03_letter_received");
        assertFalse(p.game.runtime().progress().flag("q03_delivered"));
        assertFalse(p.game.runtime().progress().flag("q03_completed"));
        assertFalse(p.game.runtime().progress().flag("q03_merchant_informed"));
        assertTrue(p.game.runtime().progress().completedOnce().contains(START));
        assertFalse(p.game.runtime().progress().completedOnce().contains(DELIVERY_EVENT));
        assertEquals(TaskState.ACTIVE, task(p));
        assertEquals(items, itemIds(p));
        scopes(p, List.of(GUIDE, DELIVERY), "char_a");
        resources(before, p);
        assertEquals(mainGoal, p.game.objective());
    }

    private static void elder(ChapterOnePlaythroughTest.Playthrough p, String map, TilePosition tile) {
        var state = p.game.snapshot().world().worldNpcs().get("char_g");
        assertNotNull(state);
        assertEquals(map, state.mapId());
        assertEquals(tile, state.tile());
        if (p.map().equals(map)) {
            assertEquals(tile, p.game.runtime().movement().position("elder"));
        } else {
            assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
        }
    }

    private static void scopes(ChapterOnePlaythroughTest.Playthrough p, List<LeaderScope> expected, String leader) {
        assertTrue(p.game.isActiveIdentity("char_a"));
        assertTrue(p.game.isActiveIdentity("char_b"));
        assertEquals(expected, p.game.snapshot().leaderScopes());
        assertEquals(leader, p.game.mapLeaderIdentity().orElseThrow());
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
    }

    private static void resources(GameSave before, ChapterOnePlaythroughTest.Playthrough p) {
        var after = p.game.snapshot();
        assertEquals(before.characters(), after.characters());
        assertEquals(before.bag(), after.bag());
        assertEquals(before.silver(), after.silver());
    }

    private static List<String> itemIds(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyItems().stream().map(item -> item.id()).toList();
    }

    private static TaskState task(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyTasks().stream().filter(task -> task.id().equals("q03")).findFirst().orElseThrow().state();
    }
}
