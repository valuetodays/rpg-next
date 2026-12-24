package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F08.02B1 regression of the formal external pack: the wall door is an interaction, not a walkable floor tile. */
class ElderHomePortalContentTest {
    @TempDir Path directory;
    private static final TilePosition WALL_DOOR = new TilePosition(0, 2);
    private static final String HOME = "maps/chapter-01/m08-elder-home.tmj";

    @Test void actualExternalPackUsesPositionEntranceAndInteractionExitWithoutChangingGeometry() throws Exception {
        Path root = directory.resolve("doors");
        fixture(root);
        var bundle = StoryContentBundle.load(root);
        assertEquals(7, bundle.manifest().maps().size());
        var home = bundle.maps().spatialCatalog().map("M08");
        assertFalse(home.collision().isWalkable(WALL_DOOR));
        assertTrue(home.collision().isWalkable(new TilePosition(1, 2)));
        assertEquals(Set.of(new ChapterPortals.Marker("exit_elder_home", WALL_DOOR, "青溪村", false)),
            Set.copyOf(bundle.portals().get("M08")));
        assertTrue(bundle.portals().get("M01").contains(new ChapterPortals.Marker(
            "elder_home_door", new TilePosition(10, 9), "青溪村·老人小屋", false)));

        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        var flags = p.game.runtime().progress().flags();
        var bag = p.game.bag();
        long silver = p.game.silver();
        for (int visit = 0; visit < 2; visit++) {
            p.door("elder_home_door", "M08", "player");
            p.approachInteractionTiles(Set.of(WALL_DOOR));
            assertEquals("M08", p.map(), "Approaching a wall door must not transfer automatically");
            assertEquals(new TilePosition(1, 2), p.player());
            p.roundTrip(directory.resolve("door-" + visit + ".sav"));
            p.interactRegion("exit_elder_home");
            p.drain();
            p.assertSpawn("M01", "from_elder_home");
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
        // Tiled omits the interaction property for position triggers.
        String interaction = ",\n            {\n              \"name\": \"interaction\",\n"
            + "              \"type\": \"string\",\n              \"value\": \"INTERACT\"\n            }";
        assertTrue(data.contains(interaction));
        Files.writeString(map, data.replace(interaction, ""));
        var chapter = root.resolve("content/chapter-01-map-content.properties");
        Files.writeString(chapter, Files.readString(chapter).replace(
            "map.M08.event.exit_home.triggers=REGION:exit_elder_home",
            "map.M08.event.exit_home.triggers=ENTER:exit_elder_home"));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(failure.getMessage().contains("Portal overlaps collision"), failure.getMessage());
    }

    @Test void interactionPortalWithNoApproachIsRejected() throws Exception {
        Path root = directory.resolve("unreachable-wall");
        fixture(root);
        Path map = root.resolve(HOME);
        String data = String.join("\n", Files.readAllLines(map));
        String old = "\"name\": \"elder-home-exit\",\n          \"type\": \"trigger\",\n          \"x\": 0,\n          \"y\": 128";
        assertTrue(data.contains(old));
        Files.writeString(map, data.replace(old, old.replace("128", "192")));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(failure.getMessage().contains("Interaction portal has no walkable neighbour"), failure.getMessage());
    }

    static void fixture(Path root) throws Exception {
        StoryContentBundle.exportBundled(root);
    }
}
