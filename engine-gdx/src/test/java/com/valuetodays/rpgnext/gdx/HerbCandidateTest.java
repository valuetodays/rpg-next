package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class HerbCandidateTest {
    @TempDir Path directory;

    static StoryContentBundle candidate(Path root) throws IOException {
        var manifest = VillageWestPathTest.candidate(root).manifest();
        Path file = root.resolve("content-pack.properties");
        Files.writeString(file, Files.readString(file).replace("assets=", "assets=objects/white-edge.png,"));
        Path image = root.resolve("objects/white-edge.png");
        Files.createDirectories(image.getParent());
        try (var png = Objects.requireNonNull(HerbCandidateTest.class.getResourceAsStream("/b4/white-edge.png"));
             var config = Objects.requireNonNull(HerbCandidateTest.class.getResourceAsStream("/b4/world.properties"))) {
            Files.copy(png, image);
            Path art = root.resolve(manifest.art());
            Files.writeString(art, Files.readString(art) + "\n" + new String(config.readAllBytes(), StandardCharsets.UTF_8));
        }
        Path chapter = root.resolve(manifest.chapter());
        Files.writeString(chapter, Files.readString(chapter) + "\nmap.M04.object.q02_herb.image=white_edge_herb\n");
        return StoryContentBundle.load(root);
    }

    @Test void oneTileWorldImageHasBottomCenterAnchorAndRequiresItsOwnFile() throws Exception {
        Path root = directory.resolve("pack");
        var bundle = candidate(root);
        var images = bundle.staticImages();
        assertEquals(StaticImageAssets.Sampling.NEAREST, images.require("white_edge_herb").sampling());
        var draw = images.anchored("white_edge_herb", 17 * 32 + 16, 8 * 32);
        assertEquals(new StaticImageAssets.Draw("objects/white-edge.png", new StaticImageAssets.Rect(0, 0, 32, 32),
            17 * 32, 8 * 32, 32, 32), draw);
        Files.delete(root.resolve(draw.path()));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }

    @Test void cancellationBeforeCommitLeavesPlantAvailable() throws Exception {
        interruptedHarvest(true);
    }

    @Test void rejectedCommitLeavesPlantAvailable() throws Exception {
        interruptedHarvest(false);
    }

    private void interruptedHarvest(boolean cancel) throws Exception {
        Path root = directory.resolve("pack");
        Path chapter = root.resolve(candidate(root).manifest().chapter());
        String data = Files.readString(chapter);
        String prefix = "map.M04.event.q02_collect.";
        // Only the temporary fixture gets a cancellation prompt or an impossible commit guard.
        String changed = cancel
            ? data.replace(prefix + "actions=8", prefix + "actions=9")
                .replace(prefix + "action.8.", prefix + "action.9.")
                + "\n" + prefix + "action.8.type=CONFIRM\n" + prefix + "action.8.prompt=取消采集？\n"
            : data.replace(prefix + "action.8.expected=investigation_open:true",
                prefix + "action.8.expected=investigation_open:false");
        assertNotEquals(data, changed);
        Files.writeString(chapter, changed);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(root));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        p.door("east_exit", "M04", "player");
        var plant = p.game.visibleMapObjects();
        assertEquals(1, plant.size());
        assertEquals("white_edge_herb", plant.getFirst().imageId());
        var held = List.copyOf(p.game.storyItems());
        var silver = p.game.silver();
        var bag = p.game.bag();
        p.interactRegion("q02_herb");
        p.expectEvent("q02_collect");
        if (cancel) {
            for (int i = 0; i < 2048 && p.game.runtime().choicePrompt() == null; i++) {
                if (p.game.runtime().dialogue() != null) {
                    p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
                } else {
                    p.game.update(.05, RuntimeCoordinator.Input.NONE);
                }
            }
            assertNotNull(p.game.runtime().choicePrompt());
            p.game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        } else {
            p.drain();
            assertTrue(p.game.runtime().history().stream().anyMatch(t -> t.outcome() == EventScheduler.Outcome.FAILED));
        }
        assertNull(p.game.runtime().activeEvent());
        assertFalse(p.game.runtime().progress().flag("q02_identified"));
        assertFalse(p.game.runtime().progress().flag("q02_collected"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M04", "q02_collect")));
        assertEquals(held, p.game.storyItems());
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(plant, p.game.visibleMapObjects());
        p.roundTrip(directory.resolve("interrupted.sav"));
        assertEquals(plant, p.game.visibleMapObjects());
        p.interactRegion("q02_herb");
        p.expectEvent("q02_collect");
    }
}
