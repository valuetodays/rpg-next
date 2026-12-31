package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class StoryInteractionTest {
    @TempDir Path root;

    @Test void overlappingCounterDispatchesOnceThenOnlyDeliveryIsAdmitted() throws Exception {
        try (var in = getClass().getResourceAsStream("/f13/pharmacy-counter.story")) {
            assertNotNull(in);
            StoryReplay.run("pharmacy-counter.story",
                new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList(), root);
        }
    }

    @Test void actorOnRegionSelectsOneBranchEvenWithAHigherPriorityRegion() throws Exception {
        StoryReplay.run("child.story", List.of(
            "door pharmacy_door M03 player", "faceAt 5 6 UP",
            "frontCheck ACTOR patient_scene,npc_fever_child_treated,npc_fever_child_default npc_fever_child_default",
            "dispatchHere npc_fever_child_default:COMPLETED", "flag child_helped false",
            "dispatchHere npc_fever_child_default:COMPLETED"), root);
    }

    @Test void previewFollowsFacingWithoutConsumingEventsOrChangingTheSave() throws Exception {
        var p = new Playthrough();
        p.door("pharmacy_door", "M03", "player");
        var origin = new TilePosition(11, 8);
        p.faceAt(origin, Direction.RIGHT);
        var side = StoryInteraction.inspect(p);
        assertEquals(new TilePosition(12, 8), side.fact().target());
        p.faceAt(origin, Direction.UP);
        var saved = p.game.snapshot();
        var runtime = p.game.runtime();
        var history = runtime.history();
        var front = StoryInteraction.inspect(p);
        assertEquals(new TilePosition(11, 9), front.fact().target());
        assertEquals("q02_confirm,q02_deliver", front.candidates());
        assertEquals("-", front.eligible());
        assertEquals(front, StoryInteraction.inspect(p));
        assertEquals(saved, p.game.snapshot());
        assertEquals(history, runtime.history());
        assertTrue(runtime.pendingEvents().isEmpty());
        assertEquals("q02_confirm:CANCELLED,q02_deliver:CANCELLED", StoryInteraction.dispatch(p));
        assertEquals(saved, p.game.snapshot());
        p.interactActor("fever_child");
        assertThrows(IllegalStateException.class, () -> StoryInteraction.inspect(p));
        assertThrows(IllegalStateException.class, () -> StoryInteraction.dispatch(p));
    }

    @Test void queuedConditionsAreCheckedAgainAfterTheFirstWriter() throws Exception {
        var pack = root.resolve("external");
        StoryContentBundle.exportBundled(pack);
        var file = pack.resolve("content/chapter-01-map-content.properties");
        var data = Files.readString(file).replace("map.M03.events=",
            "map.M03.events=trial_late,trial_early,trial_write,");
        Files.writeString(file, data + probe("trial_write", "FLAG_FALSE:trial_changed", 500)
            + probe("trial_early", "FLAG_FALSE:trial_changed", 400)
            + probe("trial_late", "FLAG_TRUE:trial_changed", 400));
        StoryReplay.run("queue.story", List.of(
            "door pharmacy_door M03 player", "faceAt 11 8 UP",
            "frontCheck REGION trial_write,trial_early,trial_late,q02_confirm,q02_deliver trial_write,trial_early",
            "dispatchHere trial_write:COMPLETED,trial_early:CANCELLED,trial_late:COMPLETED,q02_confirm:CANCELLED,q02_deliver:CANCELLED",
            "flag trial_changed true", "flag trial_early_done false", "flag trial_late_done true",
            "dispatchHere trial_early:CANCELLED,q02_confirm:CANCELLED,q02_deliver:CANCELLED",
            "saveReload", "frontCheck REGION trial_write,trial_early,trial_late,q02_confirm,q02_deliver -",
            "flag trial_late_done true"), root, StoryContentBundle.load(pack));
    }

    private static String probe(String id, String condition, int priority) {
        String flag = id.equals("trial_write") ? "trial_changed" : id + "_done";
        return """

            map.M03.event.%1$s.triggers=REGION:q02_counter;REGION:q02_counter_access
            map.M03.event.%1$s.conditions=%2$s
            map.M03.event.%1$s.actions=1
            map.M03.event.%1$s.action.1.type=SET_FLAG
            map.M03.event.%1$s.action.1.flag=%3$s
            map.M03.event.%1$s.action.1.value=true
            map.M03.event.%1$s.repeat=ONCE
            map.M03.event.%1$s.priority=%4$d
            map.M03.event.%1$s.lock=ALL
            """.formatted(id, condition, flag, priority);
    }

    @Test void wrongOrderAndStaleResultsFailAtTheExactScriptLine() throws Exception {
        String door = "door pharmacy_door M03 player";
        String face = "faceAt 11 8 UP";
        var order = assertThrows(AssertionError.class, () -> StoryReplay.run("order.story",
            List.of(door, face, "frontCheck REGION q02_deliver,q02_confirm -"), root));
        assertTrue(order.getMessage().contains("order.story:3 [M03] frontCheck"), order::getMessage);
        // Step south from the counter. Facing north at the entrance would require crossing the exit.
        var stale = assertThrows(AssertionError.class, () -> StoryReplay.run("old.story",
            List.of(door, face, "dispatchHere q02_confirm:CANCELLED,q02_deliver:CANCELLED",
                "faceAt 11 7 DOWN", "frontCheck NONE - -", "dispatchHere q02_confirm:CANCELLED,q02_deliver:CANCELLED"), root));
        assertTrue(stale.getMessage().contains("old.story:6 [M03] dispatchHere"), stale::getMessage);
    }
}
