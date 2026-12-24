package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Isolated installed-pack candidate: no bundled content is migrated in F10.03A2a. */
class DirectedDoorContentTest {
    @TempDir Path directory;

    @Test void innPairUsesAuthoredFacingThroughRealContentAndDiskSave() throws Exception {
        var root = directory.resolve("candidate");
        StoryContentBundle.exportBundled(root);
        var chapter = root.resolve("content/chapter-01-map-content.properties");
        var data = Files.readString(chapter);
        data = addFacing(data, "map.M01.event.enter_inn.action.1.spawn=player", "UP");
        data = addFacing(data, "map.M02.event.exit_inn.action.1.spawn=from_inn", "DOWN");
        Files.writeString(chapter, data);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(root));
        p.door("inn_door", "M02", "player");
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        p.game.update(0, new RuntimeCoordinator.Input(null, Direction.DOWN, false, false, List.of()));
        p.assertSpawn("M02", "player");
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        p.roundTrip(directory.resolve("inn.sav"));
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        p.door("exit_to_m01", "M01", "from_inn");
        assertEquals(Direction.DOWN, p.game.runtime().facing("player"));
        p.roundTrip(directory.resolve("village.sav"));
        assertEquals(Direction.DOWN, p.game.runtime().facing("player"));
    }

    @Test void loaderRejectsInvalidDirectionAndScriptedArrivalFacing() throws Exception {
        var root = directory.resolve("invalid");
        StoryContentBundle.exportBundled(root);
        var chapter = root.resolve("content/chapter-01-map-content.properties");
        var data = Files.readString(chapter);
        Files.writeString(chapter, addFacing(data, "map.M01.event.enter_inn.action.1.spawn=player", "DIAGONAL"));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(chapter, addFacing(data, "map.M02.event.xuyan_interview.action.41.spawn=player", "UP"));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(failure.getMessage().contains("Arrival facing is only for ordinary TRANSFER"), failure.getMessage());
    }

    private static String addFacing(String data, String spawnLine, String direction) {
        assertTrue(data.contains(spawnLine), spawnLine);
        var key = spawnLine.substring(0, spawnLine.indexOf(".spawn="));
        return data.replace(spawnLine, spawnLine + "\n" + key + ".arrivalFacing=" + direction);
    }
}
