package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F08.02B2 candidate: actual v8 narrative with external data and unique world NPC, not production activation. */
class ElderHomeLifecycleCandidateTest {
    @TempDir Path directory;
    private static final String ID = "char_g";
    private static final TilePosition HOME = new TilePosition(4, 3);
    private static final TilePosition WAITING = new TilePosition(10, 7);
    private static final TilePosition HOME_DOOR = new TilePosition(1, 2);
    private static final TilePosition VILLAGE_ARRIVAL = new TilePosition(10, 8);
    private static final TilePosition VILLAGE_DEPARTURE = new TilePosition(10, 10);

    @Test void actualStoryRoundTripAndDeliveryFromAllFourDirections() throws Exception {
        var bundle = fixture(directory.resolve("success"), "");
        var baseline = StoryContentBundle.load((Path) null);
        assertEquals(speech(baseline, "M01", "q03_start"), speech(bundle, "M08", "q03_start"));
        assertEquals(speech(baseline, "M01", "q03_deliver"), speech(bundle, "M01", "q03_deliver"));
        assertEquals(speech(baseline, "M01", "elder_chat"), speech(bundle, "M08", "elder_chat"));
        assertEquals(speech(baseline, "M01", "npc_q03_elder_delivered"),
            speech(bundle, "M08", "npc_q03_elder_delivered"));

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
                assertFalse(runtime.progress().flag("q03_delivered"));
                assertTrue(hasLetter(trial));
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
            assertEquals(List.of(WAITING, VILLAGE_ARRIVAL, new TilePosition(10, 9), VILLAGE_DEPARTURE), route);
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

    private static List<EventDefinition.Say> speech(StoryContentBundle bundle, String map, String event) {
        return bundle.chapter().catalog().map(map).events().stream()
            .filter(e -> e.id().equals(event)).findFirst().orElseThrow().actions().stream()
            .filter(EventDefinition.Say.class::isInstance).map(EventDefinition.Say.class::cast).toList();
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
        p.interactRegion("exit_elder_home");
        p.drain();
        p.assertSpawn("M01", "from_elder_home");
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
        ElderHomePortalContentTest.fixture(root);
        try (var input = ElderHomeLifecycleCandidateTest.class.getResourceAsStream("/fixtures/f08-02b2/elder-home.tmj")) {
            assertNotNull(input);
            Files.copy(input, root.resolve("maps/chapter-01/m08-elder-home.tmj"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        Path chapter = root.resolve("content/chapter-01-map-content.properties");
        Set<String> moved = Set.of("elder_chat", "q03_start", "npc_q03_elder_delivered");
        var lines = new ArrayList<String>();
        for (String original : Files.readAllLines(chapter)) {
            String line = original;
            if (moved.stream().anyMatch(id -> original.startsWith("map.M01.event." + id + "."))
                || line.startsWith("map.M01.event.q03_deliver.")
                || line.startsWith("map.M08.actor.elder.presence=")) {
                continue;
            }
            if (line.startsWith("map.M01.events=")) {
                line = "map.M01.events=" + String.join(",", Arrays.stream(line.substring("map.M01.events=".length())
                    .split(",")).filter(id -> !moved.contains(id)).toList());
            } else if (line.startsWith("map.M08.events=")) {
                line += ",elder_chat,q03_start,npc_q03_elder_delivered,npc_liuqinghe_default";
            } else if (line.equals("map.M08.actors=elder")) {
                line += ",liuqinghe";
            }
            lines.add(line);
        }
        String overlay;
        try (var input = ElderHomeLifecycleCandidateTest.class.getResourceAsStream("/fixtures/f08-02b2/lifecycle.properties")) {
            assertNotNull(input);
            overlay = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        if (reject.equals("start")) {
            String guard = "map.M08.event.q03_start.action.24.expected=investigation_open:true";
            assertTrue(overlay.contains(guard));
            overlay = overlay.replace(guard, guard.replace(":true", ":false"));
        } else if (reject.equals("deliver")) {
            String guard = "map.M01.event.q03_deliver.action.35.expected=investigation_open:true";
            assertTrue(overlay.contains(guard));
            overlay = overlay.replace(guard, guard.replace(":true", ":false"));
        }
        Files.writeString(chapter, String.join("\n", lines) + "\n" + overlay);
        return StoryContentBundle.load(root);
    }
}
