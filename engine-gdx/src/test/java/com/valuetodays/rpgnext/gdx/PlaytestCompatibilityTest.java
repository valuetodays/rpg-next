package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PlaytestCompatibilityTest {
    @TempDir Path root;

    @Test void presentationSavesResumeInIntegratedPackWithoutRepeatingRewards() throws Exception {
        var previous = QuestHandoffTest.presentationCandidate(root.resolve("D"));
        var route = root.resolve("previous-route");
        var saves = PlaytestEntry.prepare(previous, route);
        var current = IntegratedPlaytestTest.assembled(root);
        assertNotEquals(previous.manifest().revision(), current.manifest().revision());
        for (int id = 2; id <= 10; id++) {
            var disk = SaveFile.read(route.resolve("point-" + id + ".sav"));
            var baseline = GameSession.forChapter(previous.base(), previous.chapter());
            baseline.restore(disk);
            var fresh = GameSession.forChapter(current.base(), current.chapter());
            PlaytestEntry.resume(fresh, disk);
            assertEquals(saves.get(id), fresh.snapshot());
            assertEquals(baseline.objective(), fresh.objective());
            assertEquals(baseline.storyTasks(), fresh.storyTasks());
            assertEquals(baseline.storyItems(), fresh.storyItems());
            assertEquals(baseline.mapLeaderIdentity(), fresh.mapLeaderIdentity());
            assertTrue(fresh.drainResourceFeedback().isEmpty());
        }
        var p = new ChapterOnePlaythroughTest.Playthrough(current);
        p.game.restore(saves.get(8));
        p.speed();
        p.enter("warehouse_battle");
        p.expectEvent("warehouse_battle_both");
        p.drain();
        assertFalse(p.game.canSave());
        p.fight(true);
        p.drain();
        assertEquals(saves.get(9), p.game.snapshot());
        p.game.restore(saves.get(9));
        p.speed();
        var bag = p.game.bag();
        long silver = p.game.silver();
        long experience = p.game.experience();
        p.door("exit_to_m04", "M04", "from_warehouse");
        p.door("warehouse_door", "M05", "player");
        p.enter("warehouse_battle");
        assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
        assertNull(p.game.runtime().activeEvent());
        assertEquals(bag, p.game.bag());
        assertEquals(silver, p.game.silver());
        assertEquals(experience, p.game.experience());
        assertTrue(p.game.drainResourceFeedback().isEmpty());

        p.game.restore(saves.get(7));
        p.speed();
        assertTrue(items(p.game).contains("q03_letter"));
        p.talkActor("elder", "q03_deliver");
        assertFalse(items(p.game).contains("q03_letter"));
        p.game.restore(saves.get(10));
        p.speed();
        p.enter("chapter_exit");
        p.expectEvent("chapter_finish");
        p.drain();
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        p.roundTrip(root.resolve("ending.sav"));
        assertTrue(p.game.completed());
    }

    private static Set<String> items(GameSession game) {
        return game.storyItems().stream().map(item -> item.id()).collect(Collectors.toSet());
    }

    @Test void damagedOrForeignSlotsCannotReplaceLiveProgressOrManualSave() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.openInvestigation();
        var before = p.game.snapshot();
        var manual = root.resolve("manual.sav");
        var other = root.resolve("other.sav");
        SaveFile.write(manual, before);
        var bytes = Files.readAllBytes(manual);
        var changed = bytes.clone();
        changed[changed.length - 1] ^= 1;
        for (byte[] bad : new byte[][] {Arrays.copyOf(bytes, 12), changed}) {
            Files.write(other, bad);
            assertThrows(IOException.class, () -> p.game.restore(SaveFile.read(other)));
            assertEquals(before, p.game.snapshot());
        }
        var room = DebugRoomLauncher.content();
        var foreign = GameSession.forChapter(room.base(), room.chapter());
        foreign.newGame();
        SaveFile.write(other, foreign.snapshot());
        var validButForeign = SaveFile.read(other);
        assertThrows(IllegalArgumentException.class, () -> p.game.restore(validButForeign));
        assertEquals(before, p.game.snapshot());
        assertArrayEquals(bytes, Files.readAllBytes(manual));
        var fresh = GameSession.forChapter(bundle.base(), bundle.chapter());
        PlaytestEntry.resume(fresh, SaveFile.read(manual));
        assertEquals(before, fresh.snapshot());
    }
}
