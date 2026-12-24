package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MapSpatialData.TriggerMode;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F10.03A2b: isolated installed-pack geometry, not a production migration. */
class ElderHomeDirectedDoorCandidateTest {
    @TempDir Path directory;
    private static final TilePosition MARKER = new TilePosition(1, 2);
    private static final TilePosition ARRIVAL = new TilePosition(2, 2);
    private static final TilePosition NPC_PASSAGE = new TilePosition(1, 3);
    private static final TilePosition HOME = new TilePosition(4, 3);
    private static final TilePosition WAITING = new TilePosition(10, 7);

    @Test void candidateGeometryKeepsWallsFurnitureAndSeparatePassage() throws Exception {
        var originalPath = directory.resolve("original");
        StoryContentBundle.exportBundled(originalPath);
        var original = StoryContentBundle.load(originalPath);
        var bundle = fixture("geometry", "");
        var previous = original.maps().spatialCatalog().map("M08");
        var home = bundle.maps().spatialCatalog().map("M08");
        assertEquals(previous.collision(), home.collision());
        assertEquals(previous.actorAnchors(), home.actorAnchors());
        assertEquals(Set.of(MARKER), home.regions().get("exit_elder_home").tiles());
        assertEquals(ARRIVAL, home.spawnPoint("player"));
        assertEquals(TriggerMode.POSITION, home.triggers().stream()
            .filter(t -> t.regionId().equals("exit_elder_home")).findFirst().orElseThrow().mode());
        assertEquals(Set.of(new ChapterPortals.Marker("exit_elder_home", MARKER, "青溪村", false)),
            Set.copyOf(bundle.portals().get("M08")));
        assertFalse(home.collision().isWalkable(new TilePosition(0, 2)));
        for (var tile : List.of(MARKER, ARRIVAL, NPC_PASSAGE)) {
            assertTrue(home.collision().isWalkable(tile));
            assertFalse(home.actorAnchors().containsValue(tile));
        }
        assertEquals(3, Set.of(MARKER, ARRIVAL, NPC_PASSAGE).size());
        var passages = bundle.chapter().catalog().maps().values().stream()
            .flatMap(m -> m.events().stream())
            .flatMap(e -> com.valuetodays.rpgnext.core.event.EventDefinition.expandedActions(e.actions()).stream())
            .filter(CrossNpc.class::isInstance).map(CrossNpc.class::cast)
            .map(CrossNpc::passage).filter(p -> p.fromMap().equals("M08") || p.toMap().equals("M08")).toList();
        assertEquals(2, passages.size());
        assertTrue(passages.stream().allMatch(p -> p.fromMap().equals("M08")
            ? p.exit().equals(NPC_PASSAGE) : p.arrival().equals(NPC_PASSAGE)));
    }

    @Test void bothDirectionsTouchOnlyWithFacingHeldKeyAndDiskRestore() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(fixture("revisit", ""));
        var flags = p.game.runtime().progress().flags();
        var bag = p.game.bag();
        long silver = p.game.silver();
        for (int visit = 0; visit < 2; visit++) {
            enter(p);
            p.game.update(0, new RuntimeCoordinator.Input(null, Direction.LEFT, false, false, List.of()));
            p.assertSpawn("M08", "player");
            assertEquals(Direction.RIGHT, p.game.runtime().facing("player"));
            p.roundTrip(directory.resolve("in-" + visit + ".sav"));
            assertEquals(Direction.RIGHT, p.game.runtime().facing("player"));
            p.interactRegion("exit_elder_home");
            assertEquals("M08", p.map(), "E is no longer the exit trigger");
            leave(p);
            p.game.update(0, new RuntimeCoordinator.Input(null, Direction.RIGHT, false, false, List.of()));
            p.assertSpawn("M01", "from_elder_home");
            assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
            p.roundTrip(directory.resolve("out-" + visit + ".sav"));
            assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
            assertEquals(flags, p.game.runtime().progress().flags());
            assertEquals(bag, p.game.bag());
            assertEquals(silver, p.game.silver());
        }
    }

    @Test void actualQ03LifecycleAndCurrentSaveSurviveNewPassage() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(fixture("lifecycle", ""));
        // Preserve the original one-time introductory dialogue before checking the post-delivery repeatable line.
        enter(p);
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_elder_default", "针线");
        leave(p);
        open(p);
        enter(p);
        p.talkActor("elder", "q03_start");
        p.flag("q03_started");
        assertWorld(p, "M01", new TilePosition(10, 8));
        assertEquals("M08", p.map());
        p.roundTrip(directory.resolve("started.sav"));
        leave(p);
        p.settleElder(WAITING);
        p.roundTrip(directory.resolve("waiting.sav"));
        enter(p);
        assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
        leave(p);
        p.settleElder(WAITING);
        accept(p);
        p.talkActor("elder", "q03_deliver");
        p.flag("q03_completed");
        p.flag("q03_delivered");
        assertFalse(hasLetter(p));
        assertWorld(p, "M08", NPC_PASSAGE);
        p.roundTrip(directory.resolve("delivered.sav"));
        enter(p);
        p.settleElder(HOME);
        p.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
        p.roundTrip(directory.resolve("home.sav"));
        leave(p);
        assertWorld(p, "M08", HOME);
    }

    @Test void rejectedDepartureAndReturnKeepNpcAndAllowRetry() throws Exception {
        var valid = fixture("retry", "");
        for (String reject : List.of("start", "deliver")) {
            var p = new ChapterOnePlaythroughTest.Playthrough(fixture("reject-" + reject, reject));
            open(p);
            enter(p);
            if (reject.equals("deliver")) {
                p.talkActor("elder", "q03_start");
                leave(p);
                p.settleElder(WAITING);
                accept(p);
            }
            String map = p.map();
            String event = "q03_" + reject;
            p.talkActor("elder", event);
            assertEquals(map, p.map());
            assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey(map, event)));
            assertFalse(p.game.runtime().progress().flag(reject.equals("start") ? "q03_started" : "q03_completed"));
            assertEquals(reject.equals("deliver"), hasLetter(p));
            assertWorld(p, map, reject.equals("start") ? NPC_PASSAGE : new TilePosition(10, 10));
            p.roundTrip(directory.resolve("rejected-" + reject + ".sav"));
            var retry = new ChapterOnePlaythroughTest.Playthrough(valid);
            retry.game.restore(p.game.snapshot());
            retry.speed();
            retry.settleElder(reject.equals("start") ? HOME : WAITING);
            retry.talkActor("elder", event);
            if (reject.equals("start")) {
                retry.flag("q03_started");
                assertWorld(retry, "M01", new TilePosition(10, 8));
            } else {
                retry.flag("q03_completed");
                assertFalse(hasLetter(retry));
                assertWorld(retry, "M08", NPC_PASSAGE);
            }
        }
    }

    private static void open(ChapterOnePlaythroughTest.Playthrough p) {
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
    }

    private static void enter(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("elder_home_door", "M08", "player");
        assertEquals(ARRIVAL, p.player());
        assertEquals(Direction.RIGHT, p.game.runtime().facing("player"));
    }

    private static void leave(ChapterOnePlaythroughTest.Playthrough p) {
        p.door("exit_elder_home", "M01", "from_elder_home");
        assertEquals(new TilePosition(9, 9), p.player());
        assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
    }

    private static void accept(ChapterOnePlaythroughTest.Playthrough p) {
        p.talkActor("merchant", "q03_inquire");
        p.talkActor("merchant", "q03_accept");
        p.flag("q03_letter_received");
        assertTrue(hasLetter(p));
    }

    private static boolean hasLetter(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.storyItems().stream().anyMatch(i -> i.id().equals("q03_letter"));
    }

    private static void assertWorld(ChapterOnePlaythroughTest.Playthrough p, String map, TilePosition tile) {
        var state = p.game.snapshot().world().worldNpcs().get("char_g");
        assertEquals(map, state.mapId());
        assertEquals(tile, state.tile());
        if (map.equals(p.map())) {
            assertEquals(tile, p.game.runtime().movement().position("elder"));
        } else {
            assertFalse(p.game.runtime().movement().positions().containsKey("elder"));
        }
    }

    private StoryContentBundle fixture(String name, String reject) throws Exception {
        Path root = directory.resolve(name);
        StoryContentBundle.exportBundled(root);
        Path map = root.resolve("maps/chapter-01/m08-elder-home.tmj");
        // The Windows checkout may export CRLF; match the same authored content on either platform.
        var tmj = Files.readString(map).replace("\r\n", "\n");
        tmj = replace(tmj, "\"name\": \"elder-home-exit\",\n          \"type\": \"trigger\",\n          \"x\": 0",
            "\"name\": \"elder-home-exit\",\n          \"type\": \"trigger\",\n          \"x\": 32");
        tmj = replace(tmj, ",\n            {\n              \"name\": \"interaction\",\n"
            + "              \"type\": \"string\",\n              \"value\": \"INTERACT\"\n            }", "");
        tmj = replace(tmj, "\"name\": \"player\",\n          \"type\": \"point\",\n          \"x\": 48,\n          \"y\": 112",
            "\"name\": \"player\",\n          \"type\": \"point\",\n          \"x\": 80,\n          \"y\": 144");
        Files.writeString(map, tmj);
        Path chapter = root.resolve("content/chapter-01-map-content.properties");
        var data = Files.readString(chapter).replace("\r\n", "\n");
        data = replace(data, "map.M08.event.exit_home.triggers=REGION:exit_elder_home",
            "map.M08.event.exit_home.triggers=ENTER:exit_elder_home");
        data = replace(data, "map.M08.event.exit_home.conditions=\n",
            "map.M08.event.exit_home.conditions=REGION:exit_elder_home\n");
        data = replace(data, "map.M08.event.exit_home.action.1.spawn=from_elder_home",
            "map.M08.event.exit_home.action.1.spawn=from_elder_home\nmap.M08.event.exit_home.action.1.arrivalFacing=LEFT");
        data = replace(data, "map.M01.event.enter_home.action.1.spawn=player",
            "map.M01.event.enter_home.action.1.spawn=player\nmap.M01.event.enter_home.action.1.arrivalFacing=RIGHT");
        data = replace(data, "map.M08.event.q03_start.action.22.targets=1,2",
            "map.M08.event.q03_start.action.22.targets=1,3");
        data = replace(data, "M08/1,2/M01/10,8/DOWN", "M08/1,3/M01/10,8/DOWN");
        data = replace(data, "M01/10,10/M08/1,2/RIGHT", "M01/10,10/M08/1,3/RIGHT");
        if (reject.equals("start")) {
            data = replace(data, "map.M08.event.q03_start.action.24.expected=investigation_open:true",
                "map.M08.event.q03_start.action.24.expected=investigation_open:false");
        } else if (reject.equals("deliver")) {
            data = replace(data, "map.M01.event.q03_deliver.action.35.expected=investigation_open:true",
                "map.M01.event.q03_deliver.action.35.expected=investigation_open:false");
        }
        Files.writeString(chapter, data);
        return StoryContentBundle.load(root);
    }

    private static String replace(String text, String old, String value) {
        assertTrue(text.contains(old), old);
        assertEquals(text.indexOf(old), text.lastIndexOf(old), old);
        return text.replace(old, value);
    }
}
