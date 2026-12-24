package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F10.03B2 formal position portal and preserved F08.02B1 legacy negative cases. */
class ElderHomePortalContentTest {
    @TempDir Path directory;
    private static final TilePosition WALL_DOOR = new TilePosition(0, 2);
    private static final String HOME = "maps/chapter-01/m08-elder-home.tmj";

    @Test void actualExternalPackUsesPositionEntranceAndExitWithoutChangingGeometry() throws Exception {
        Path root = directory.resolve("doors");
        fixture(root);
        var bundle = StoryContentBundle.load(root);
        assertEquals(7, bundle.manifest().maps().size());
        var home = bundle.maps().spatialCatalog().map("M08");
        assertFalse(home.collision().isWalkable(WALL_DOOR));
        assertTrue(home.collision().isWalkable(new TilePosition(1, 2)));
        assertEquals(Set.of(new ChapterPortals.Marker("exit_elder_home", new TilePosition(1, 2), "青溪村", false)),
            Set.copyOf(bundle.portals().get("M08")));
        assertTrue(bundle.portals().get("M01").contains(new ChapterPortals.Marker(
            "elder_home_door", new TilePosition(10, 9), "青溪村·老人小屋", false)));

        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        var flags = p.game.runtime().progress().flags();
        var bag = p.game.bag();
        long silver = p.game.silver();
        for (int visit = 0; visit < 2; visit++) {
            p.door("elder_home_door", "M08", "player");
            assertEquals(new TilePosition(2, 2), p.player());
            p.approachInteractionTiles(Set.of(new TilePosition(1, 2)));
            assertEquals("M08", p.map(), "Approaching the marker must not transfer automatically");
            p.roundTrip(directory.resolve("door-" + visit + ".sav"));
            p.door("exit_elder_home", "M01", "from_elder_home");
            assertEquals(flags, p.game.runtime().progress().flags());
            assertEquals(bag, p.game.bag());
            assertEquals(silver, p.game.silver());
        }
    }

    @Test void blockedWallCannotBeReclassifiedAsPositionPortal() throws Exception {
        Path root = directory.resolve("position-wall");
        fixture(root);
        Path map = root.resolve(HOME);
        String data = String.join("\n", Files.readAllLines(map));
        String marker = "\"name\": \"elder-home-exit\",\n          \"type\": \"trigger\",\n          \"x\": 32";
        assertTrue(data.contains(marker));
        Files.writeString(map, data.replace(marker, marker.replace("32", "0")));
        var chapter = root.resolve("content/chapter-01-map-content.properties");
        String chapterData = Files.readString(chapter).replace("\r\n", "\n");
        // Directed validation catches the malformed marker before the legacy portal catalog does.
        var directed = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(directed.getMessage().contains("Directed door requires a walkable single-tile cross-map entry"),
            directed.getMessage());
        Files.writeString(chapter, withoutExitFacing(chapterData));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(failure.getMessage().contains("Portal overlaps collision"), failure.getMessage());
    }

    @Test void interactionPortalWithNoApproachIsRejected() throws Exception {
        Path root = directory.resolve("unreachable-wall");
        fixture(root);
        Path map = root.resolve(HOME);
        String data = String.join("\n", Files.readAllLines(map));
        String old = "\"name\": \"elder-home-exit\",\n          \"type\": \"trigger\",\n          \"x\": 32,\n          \"y\": 128";
        assertTrue(data.contains(old));
        String target = "\"name\": \"targetMap\",\n              \"type\": \"string\",\n              \"value\": \"M01\"\n            }";
        assertTrue(data.contains(target));
        String interaction = ",\n            {\n              \"name\": \"interaction\",\n"
            + "              \"type\": \"string\",\n              \"value\": \"INTERACT\"\n            }";
        Files.writeString(map, data.replace(old, old.replace("\"x\": 32", "\"x\": 0").replace("128", "192"))
            .replace(target, target + interaction));
        var chapter = root.resolve("content/chapter-01-map-content.properties");
        String chapterData = withoutExitFacing(Files.readString(chapter).replace("\r\n", "\n"));
        String enter = "map.M08.event.exit_home.triggers=ENTER:exit_elder_home";
        String condition = "map.M08.event.exit_home.conditions=REGION:exit_elder_home";
        assertTrue(chapterData.contains(enter));
        assertTrue(chapterData.contains(condition));
        Files.writeString(chapter, chapterData.replace(enter, enter.replace("ENTER:", "REGION:"))
            .replace(condition, "map.M08.event.exit_home.conditions="));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(failure.getMessage().contains("Interaction portal has no walkable neighbour"), failure.getMessage());
    }

    private static String withoutExitFacing(String data) {
        String facing = "map.M08.event.exit_home.action.1.arrivalFacing=LEFT\n";
        assertTrue(data.contains(facing));
        return data.replace(facing, "");
    }

    static void fixture(Path root) throws Exception {
        StoryContentBundle.exportBundled(root);
    }
}
