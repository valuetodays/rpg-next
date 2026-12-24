package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Isolated F08.02B1 external pack: the wall door is an interaction, not a walkable floor tile. */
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

    private static void fixture(Path root) throws Exception {
        StoryContentBundle.exportBundled(root);
        copy("/fixtures/f08-01/village.tmj", root.resolve("maps/chapter-01/m01-qingxi-village.tmj"));
        copy("/fixtures/f08-01/elder-home.tmj", root.resolve(HOME));
        Path manifest = root.resolve("content-pack.properties");
        Files.writeString(manifest, Files.readString(manifest)
            .replace("maps=M01,M02,M03,M04,M05,M07", "maps=M01,M02,M03,M04,M05,M07,M08")
            .stripTrailing() + "\nmap.M08=" + HOME + "\n");
        Path art = root.resolve("content/chapter-01-story-art.properties");
        Files.writeString(art, Files.readString(art).stripTrailing() + "\nmap.M08=COURTYARD\n");
        Path chapter = root.resolve("content/chapter-01-map-content.properties");
        String data = Files.readString(chapter)
            .replace("maps=M01,M02,M03,M04,M05,M07", "maps=M01,M02,M03,M04,M05,M07,M08")
            .replace("map.M01.events=", "map.M01.events=enter_home,");
        Files.writeString(chapter, data.stripTrailing() + "\n" + """
            map.M01.event.enter_home.triggers=ENTER:elder_home_door
            map.M01.event.enter_home.conditions=REGION:elder_home_door
            map.M01.event.enter_home.actions=1
            map.M01.event.enter_home.action.1.type=TRANSFER
            map.M01.event.enter_home.action.1.map=M08
            map.M01.event.enter_home.action.1.spawn=player
            map.M01.event.enter_home.repeat=REPEATABLE
            map.M01.event.enter_home.priority=100
            map.M01.event.enter_home.lock=PARTICIPANTS

            map.M08.name=青溪村·老人小屋
            map.M08.actors=elder
            map.M08.actor.elder.name=修理旧物的老人
            map.M08.actor.elder.presence=SCENE_ONLY
            map.M08.events=exit_home,npc_elder_default
            map.M08.event.exit_home.triggers=REGION:exit_elder_home
            map.M08.event.exit_home.conditions=
            map.M08.event.exit_home.actions=1
            map.M08.event.exit_home.action.1.type=TRANSFER
            map.M08.event.exit_home.action.1.map=M01
            map.M08.event.exit_home.action.1.spawn=from_elder_home
            map.M08.event.exit_home.repeat=REPEATABLE
            map.M08.event.exit_home.priority=100
            map.M08.event.exit_home.lock=PARTICIPANTS
            map.M08.event.npc_elder_default.triggers=ACTOR:elder
            map.M08.event.npc_elder_default.conditions=
            map.M08.event.npc_elder_default.actions=1
            map.M08.event.npc_elder_default.action.1.type=SAY
            map.M08.event.npc_elder_default.action.1.speaker=修理旧物的老人
            map.M08.event.npc_elder_default.action.1.text=道理不值钱，针线才值钱。
            map.M08.event.npc_elder_default.repeat=REPEATABLE
            map.M08.event.npc_elder_default.priority=0
            map.M08.event.npc_elder_default.lock=PARTICIPANTS
            """);
    }

    private static void copy(String resource, Path destination) throws Exception {
        try (var input = ElderHomePortalContentTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, resource);
            Files.copy(input, destination, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
