package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F08.02B2 regression: formal external data matches independently verified candidate and unique world NPC. */
class ElderHomeLifecycleCandidateTest {
    @TempDir Path directory;
    private static final String ID = "char_g";
    private static final TilePosition HOME = new TilePosition(4, 3);
    private static final TilePosition WAITING = new TilePosition(10, 7);
    private static final TilePosition HOME_DOOR = new TilePosition(1, 3);
    private static final TilePosition VILLAGE_ARRIVAL = new TilePosition(10, 8);
    private static final TilePosition VILLAGE_DEPARTURE = new TilePosition(10, 10);

    @Test void actualStoryRoundTripAndDeliveryFromAllFourDirections() throws Exception {
        var bundle = fixture(directory.resolve("success"), "");
        // fixture() compares every authored migrated key to the independently verified B2A overlay.

        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        remote(p, "M08", HOME);
        enterHome(p);
        local(p, HOME);
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        assertEquals(TaskState.NOT_STARTED, task(p));
        p.roundTrip(directory.resolve("home-before.sav"));
        leaveHome(p);
        remote(p, "M08", HOME);

        openInvestigation(p);
        enterHome(p);
        var silver = p.game.silver();
        var bag = p.game.bag();
        var scopes = p.game.snapshot().leaderScopes();
        start(p);
        assertEquals(scopes, p.game.snapshot().leaderScopes());
        p.roundTrip(directory.resolve("departed-home.sav"));
        leaveHome(p);
        settle(p, WAITING);
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        p.roundTrip(directory.resolve("waiting.sav"));
        enterHome(p);
        remote(p, "M01", WAITING);
        leaveHome(p);
        local(p, WAITING);
        accept(p);
        var accepted = p.game.snapshot();
        p.roundTrip(directory.resolve("letter-held.sav"));

        for (Direction approach : Direction.values()) {
            var trial = new ChapterOnePlaythroughTest.Playthrough(bundle);
            trial.game.restore(accepted);
            trial.speed();
            local(trial, WAITING);
            trial.interactActorFrom("elder", approach);
            trial.expectEvent("q03_deliver");
            var route = new ArrayList<TilePosition>();
            trial.drain(runtime -> {
                assertEquals("M01", runtime.map().id());
                boolean crossed = runtime.progress().flag("q03_delivered");
                assertEquals(crossed, runtime.progress().flag("q03_completed"));
                assertEquals(!crossed, hasLetter(trial));
                assertFalse(runtime.progress().completedOnce().contains(new EventKey("M01", "q03_deliver")));
                assertFalse(trial.game.canSave());
                if (crossed) {
                    assertFalse(runtime.movement().positions().containsKey("elder"));
                }
                if (runtime.dialogue() != null && runtime.dialogue().text().equals("若是他日后知道了，怪你多事呢？")) {
                    assertTrue(crossed);
                    assertTrue(runtime.locked("player"));
                }
                if (runtime.dialogue() != null && runtime.dialogue().text().startsWith("老人家，我们遇见了")) {
                    assertEquals(new TilePosition(10, 6), runtime.movement().position("player"));
                    assertEquals(new TilePosition(11, 6), runtime.movement().position("liuqinghe"));
                    assertEquals(WAITING, runtime.movement().position("elder"));
                }
                var at = runtime.movement().positions().get("elder");
                if (at != null && (route.isEmpty() || !route.getLast().equals(at))) {
                    route.add(at);
                }
            });
            assertEquals(List.of(WAITING, VILLAGE_ARRIVAL, new TilePosition(10, 9)), route.subList(0, 3));
            assertTrue(route.size() == 3 || route.equals(List.of(WAITING, VILLAGE_ARRIVAL,
                new TilePosition(10, 9), VILLAGE_DEPARTURE)));
            delivered(trial);
            assertEquals(scopes, trial.game.snapshot().leaderScopes());
            assertEquals(silver, trial.game.silver());
            assertEquals(bag, trial.game.bag());
            trial.roundTrip(directory.resolve("delivered-" + approach + ".sav"));
            enterHome(trial);
            settle(trial, HOME);
            trial.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
            trial.roundTrip(directory.resolve("returned-" + approach + ".sav"));
            leaveHome(trial);
            remote(trial, "M08", HOME);
            trial.talkActor("merchant", "q03_merchant_report");
            trial.flag("q03_merchant_informed");
        }
    }

    @Test void rejectingEitherTerminalGuardKeepsSourceNpcAndAllowsCurrentSaveRetry() throws Exception {
        var valid = fixture(directory.resolve("valid"), "");
        for (String rejected : List.of("start", "deliver")) {
            var invalid = fixture(directory.resolve("reject-" + rejected), rejected);
            var p = new ChapterOnePlaythroughTest.Playthrough(invalid);
            openInvestigation(p);
            enterHome(p);
            if (rejected.equals("deliver")) {
                start(p);
                leaveHome(p);
                settle(p, WAITING);
                accept(p);
            }
            String map = p.map();
            String event = "q03_" + rejected;
            var beforeScopes = p.game.snapshot().leaderScopes();
            var beforeBag = p.game.bag();
            var beforeSilver = p.game.silver();
            p.talkActor("elder", event);
            assertEquals(map, p.map());
            assertFalse(p.game.runtime().progress().flag(rejected.equals("start") ? "q03_started" : "q03_delivered"));
            assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey(map, event)));
            assertEquals(rejected.equals("deliver"), hasLetter(p));
            assertFalse(p.game.runtime().progress().flag("q03_completed"));
            assertEquals(rejected.equals("start") ? TaskState.NOT_STARTED : TaskState.ACTIVE, task(p));
            local(p, rejected.equals("start") ? HOME_DOOR : VILLAGE_DEPARTURE);
            assertEquals(beforeScopes, p.game.snapshot().leaderScopes());
            assertEquals(beforeBag, p.game.bag());
            assertEquals(beforeSilver, p.game.silver());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            p.roundTrip(directory.resolve("rejected-" + rejected + ".sav"));

            // A corrected external pack with the same actor identities and current save schema.
            var retry = new ChapterOnePlaythroughTest.Playthrough(valid);
            retry.game.restore(p.game.snapshot());
            retry.speed();
            settle(retry, rejected.equals("start") ? HOME : WAITING);
            if (rejected.equals("start")) {
                start(retry);
            } else {
                retry.talkActor("elder", "q03_deliver");
                delivered(retry);
            }
        }
    }

    @Test void invalidPrivateTailCannotReturnElderOrReleaseLetterAndCorrectedPackCanRetry() throws Exception {
        var valid = fixture(directory.resolve("tail-valid"), "");
        for (String reject : List.of("bad-face", "bad-cleanup")) {
            var p = new ChapterOnePlaythroughTest.Playthrough(fixture(directory.resolve(reject), reject));
            openInvestigation(p);
            enterHome(p);
            start(p);
            leaveHome(p);
            settle(p, WAITING);
            accept(p);
            var before = p.game.snapshot();
            // An outer leader scope must survive both failure and successful retry.
            var scopes = new ArrayList<com.valuetodays.rpgnext.core.content.GameSave.LeaderScope>();
            scopes.add(new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope("fixture.chapter", "char_b"));
            scopes.addAll(before.leaderScopes());
            p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(before.world(),
                before.characters(), before.bag(), before.silver(), scopes));
            p.speed();
            p.interactActor("elder");
            p.expectEvent("q03_deliver");
            p.drain(runtime -> {
                assertFalse(runtime.progress().flag("q03_delivered"));
                assertFalse(runtime.progress().flag("q03_completed"));
                assertTrue(hasLetter(p));
                assertTrue(runtime.dialogue() == null
                    || !runtime.dialogue().text().equals("若是他日后知道了，怪你多事呢？"));
            });
            assertTrue(p.game.runtime().history().stream().anyMatch(trace ->
                "NPC_CROSS_COMMIT".equals(trace.actionType())
                    && trace.outcome() == com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.FAILED));
            local(p, VILLAGE_DEPARTURE);
            assertTrue(hasLetter(p));
            assertEquals(TaskState.ACTIVE, task(p));
            assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q03_deliver")));
            assertEquals(scopes, p.game.snapshot().leaderScopes());
            assertEquals(before.bag(), p.game.bag());
            assertEquals(before.silver(), p.game.silver());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            p.roundTrip(directory.resolve(reject + ".sav"));
            var retry = new ChapterOnePlaythroughTest.Playthrough(valid);
            retry.game.restore(p.game.snapshot());
            retry.speed();
            settle(retry, WAITING);
            retry.talkActor("elder", "q03_deliver");
            delivered(retry);
            assertEquals(List.of(scopes.getFirst()), retry.game.snapshot().leaderScopes());
            assertEquals("char_b", retry.game.mapLeaderIdentity().orElseThrow());
            assertEquals(before.silver(), retry.game.silver());
            assertEquals(before.bag(), retry.game.bag());
        }
    }

    private static void openInvestigation(ChapterOnePlaythroughTest.Playthrough p) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        remote(p, "M08", HOME);
    }

    private static void enterHome(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("elder_home_door", "M08", "player");
    }

    private static void leaveHome(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("exit_elder_home", "M01", "from_elder_home");
    }

    private static void start(ChapterOnePlaythroughTest.Playthrough p) {
        p.interactActor("elder");
        p.expectEvent("q03_start");
        var sawWalk = new boolean[1];
        p.drain(runtime -> {
            if (runtime.movement().positions().containsKey("elder") && runtime.movement().process("elder") != null) {
                sawWalk[0] = true;
            }
            assertEquals("M08", runtime.map().id());
            assertFalse(runtime.progress().flag("q03_started"));
            if (runtime.dialogue() != null) {
                assertEquals(new TilePosition(4, 4), runtime.movement().position("player"));
                assertEquals(new TilePosition(3, 4), runtime.movement().position("liuqinghe"));
            }
        });
        assertTrue(sawWalk[0], "Elder must walk toward the indoor passage before crossing");
        p.flag("q03_started");
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M08", "q03_start")));
        assertEquals(TaskState.ACTIVE, task(p));
        remote(p, "M01", VILLAGE_ARRIVAL);
    }

    private static void accept(ChapterOnePlaythroughTest.Playthrough p) {
        p.talkActor("merchant", "q03_inquire");
        p.talkActor("merchant", "q03_accept");
        p.flag("q03_letter_received");
        assertTrue(hasLetter(p));
    }

    private static void delivered(ChapterOnePlaythroughTest.Playthrough p) {
        p.flag("q03_completed");
        p.flag("q03_delivered");
        assertFalse(hasLetter(p));
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "q03_deliver")));
        assertEquals(TaskState.COMPLETE, task(p));
        remote(p, "M08", HOME_DOOR);
    }

    private static TaskState task(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyTasks().stream().filter(task -> task.id().equals("q03")).findFirst().orElseThrow().state();
    }

    private static boolean hasLetter(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyItems().stream().anyMatch(item -> item.id().equals("q03_letter"));
    }

    private static void local(ChapterOnePlaythroughTest.Playthrough p, TilePosition tile) {
        assertEquals(tile, p.game.runtime().movement().position("elder"));
        var state = p.game.snapshot().world().worldNpcs().get(ID);
        assertEquals(p.map(), state.mapId());
        assertEquals(tile, state.tile());
    }

    private static void remote(ChapterOnePlaythroughTest.Playthrough p, String map, TilePosition tile) {
        assertNotEquals(map, p.map());
        assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
        var state = p.game.snapshot().world().worldNpcs().get(ID);
        assertEquals(map, state.mapId());
        assertEquals(tile, state.tile());
    }

    private static void settle(ChapterOnePlaythroughTest.Playthrough p, TilePosition tile) {
        for (int i = 0; i < 1500; i++) {
            if (p.game.canSave() && tile.equals(p.game.runtime().movement().positions().get("elder"))) {
                local(p, tile);
                return;
            }
            p.game.update(.01, RuntimeCoordinator.Input.NONE);
        }
        fail("NPC did not settle at " + p.map() + "/" + tile);
    }

    private static StoryContentBundle fixture(Path root, String reject) throws Exception {
        StoryContentBundle.exportBundled(root);
        Path chapter = root.resolve("content/chapter-01-map-content.properties");
        String data = Files.readString(chapter);
        String overlay;
        try (var input = ElderHomeLifecycleCandidateTest.class.getResourceAsStream("/fixtures/f08-02b2/lifecycle.properties")) {
            assertNotNull(input);
            overlay = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        var actual = Set.copyOf(data.lines().toList());
        for (String line : overlay.lines().filter(value -> !value.isBlank() && !value.startsWith("#")).toList()) {
            // F10.03 supersedes the three passage values; F10.04B reorders only Q03 delivery.
            String expected = switch (line) {
                case "map.M08.event.q03_start.action.22.targets=1,2" ->
                    "map.M08.event.q03_start.action.22.targets=1,3";
                case "map.M08.event.q03_start.action.24.route=M08/1,2/M01/10,8/DOWN" ->
                    "map.M08.event.q03_start.action.24.route=M08/1,3/M01/10,8/DOWN";
                case "map.M01.event.q03_deliver.action.35.route=M01/10,10/M08/1,2/RIGHT" ->
                    "map.M01.event.q03_deliver.action.35.route=M01/10,10/M08/1,3/RIGHT";
                default -> line;
            };
            String delivery = "map.M01.event.q03_deliver.action.";
            if (expected.startsWith(delivery)) {
                int end = expected.indexOf('.', delivery.length());
                int action = Integer.parseInt(expected.substring(delivery.length(), end));
                if (action >= 18) {
                    int reordered = action == 35 ? 18 : action + 1;
                    expected = delivery + reordered + expected.substring(end);
                }
            }
            assertTrue(actual.contains(expected), "Production must preserve verified candidate key: " + expected);
        }
        assertTrue(actual.contains("map.M01.event.q03_deliver.action.18.dialogueTail=true"));
        assertTrue(actual.contains("map.M01.event.q03_deliver.action.18.sceneTail=true"));
        if (reject.equals("start")) {
            String guard = "map.M08.event.q03_start.action.24.expected=investigation_open:true";
            assertTrue(data.contains(guard));
            data = data.replace(guard, guard.replace(":true", ":false"));
        } else if (reject.equals("deliver")) {
            String guard = "map.M01.event.q03_deliver.action.18.expected=investigation_open:true";
            assertTrue(data.contains(guard));
            data = data.replace(guard, guard.replace(":true", ":false"));
        }
        if (reject.equals("bad-face")) {
            String face = "map.M01.event.q03_deliver.action.19.actor=liuqinghe";
            assertTrue(data.contains(face));
            data = data.replace(face, "map.M01.event.q03_deliver.action.19.actor=elder");
        } else if (reject.equals("bad-cleanup")) {
            String despawn = "map.M01.event.q03_deliver.action.33.type=DESPAWN_ACTOR";
            assertTrue(data.contains(despawn));
            data = data.replace(despawn, "map.M01.event.q03_deliver.action.33.type=WAIT");
            data = data.replace("map.M01.event.q03_deliver.action.33.actor=liuqinghe",
                "map.M01.event.q03_deliver.action.33.seconds=0");
        }
        Files.writeString(chapter, data);
        return StoryContentBundle.load(root);
    }
}
