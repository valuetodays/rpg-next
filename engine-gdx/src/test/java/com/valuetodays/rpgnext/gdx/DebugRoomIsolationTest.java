package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DebugRoomIsolationTest {
    @TempDir Path directory;

    @Test void isolatedContentIsNotPartOfTheProductExportOrNormalNewGame() throws Exception {
        var debug = DebugRoomLauncher.content();
        var normal = StoryContentBundle.load((Path) null);
        assertEquals(Set.of("DEBUG_ROOM"), debug.manifest().maps().keySet());
        assertEquals(Set.of("DEBUG_ROOM"), debug.chapter().catalog().maps().keySet());
        assertEquals("DEBUG_ROOM", debug.chapter().initialMap());
        assertEquals(Set.of("M01", "M02", "M03", "M04", "M05", "M07", "M08", "M09"), normal.manifest().maps().keySet());
        assertEquals("M01", normal.chapter().initialMap());
        assertEquals("debug-room-f10-09b", debug.manifest().revision());
        assertEquals("chapter-01-classified-v21", normal.manifest().revision());
        assertEquals(Set.of("gain_item", "chest", "batch_receipts"), Set.copyOf(debug.chapter().objects()
            .definitions().stream().map(o -> o.id()).toList()));
        assertEquals(Set.of("q02_herb", "warehouse_supply_chest"), Set.copyOf(normal.chapter().objects().definitions().stream().map(o -> o.id()).toList()));
        Path exported = directory.resolve("production");
        StoryContentBundle.exportBundled(exported);
        assertEquals(normal.manifest(), StoryContentBundle.load(exported).manifest());
        try (var paths = Files.walk(exported)) {
            assertTrue(paths.noneMatch(path -> path.toString().contains("debug-room")));
        }
        assertFalse(normal.manifest().files().stream().anyMatch(path -> path.contains("debug")));
        assertTrue(debug.portals().get("DEBUG_ROOM").isEmpty());
        assertFalse(normal.chapter().catalog().maps().values().stream()
            .flatMap(map -> map.events().stream())
            .anyMatch(event -> event.id().equals("choice_two") || event.id().equals("choice_four")
                || event.actions().stream().anyMatch(action ->
                    action instanceof com.valuetodays.rpgnext.core.event.EventDefinition.DialogueChoice)));
        assertTrue(debug.chapter().catalog().map("DEBUG_ROOM").events().stream()
            .anyMatch(event -> event.id().equals("choice_two")));
        assertTrue(debug.chapter().catalog().map("DEBUG_ROOM").events().stream()
            .anyMatch(event -> event.id().equals("choice_four")));
        assertFalse(normal.chapter().catalog().maps().values().stream()
            .flatMap(map -> map.events().stream())
            .anyMatch(event -> Set.of("party_setup", "battle_restricted", "battle_full", "dialogue_icons").contains(event.id())
                || event.actions().stream().anyMatch(action ->
                    action instanceof com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle start
                    && !start.excluded().isEmpty())));
        assertTrue(debug.chapter().catalog().map("DEBUG_ROOM").events().stream()
            .filter(event -> event.id().equals("battle_restricted"))
            .flatMap(event -> event.actions().stream())
            .anyMatch(action -> action instanceof com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle start
                && start.excluded().equals(List.of("char_b"))));
    }

    @Test void realInteractionRepeatsAndResetReplacesSessionAndDeletesBothIsolatedSlots() throws Exception {
        Path saveDirectory;
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            saveDirectory = run.saveDirectory();
            var initial = run.session().snapshot();
            var originalSession = run.session();
            assertEquals(new TilePosition(2, 2), originalSession.runtime().movement().position("player"));
            assertFalse(originalSession.runtime().progress().flag("debug_probe_seen"));
            for (int i = 0; i < 2; i++) {
                probe(originalSession);
                assertTrue(originalSession.runtime().progress().flag("debug_probe_seen"));
                assertFalse(originalSession.runtime().progress().flag("story_finished"));
            }
            assertNotEquals(initial, originalSession.snapshot());
            for (String slot : List.of("manual.sav", "auto.sav")) {
                Path path = saveDirectory.resolve(slot);
                SaveFile.write(path, originalSession.snapshot());
                assertEquals(originalSession.snapshot(), SaveFile.read(path));
            }
            var reset = run.reset();
            assertNotSame(originalSession, reset);
            assertEquals(initial, reset.snapshot());
            assertFalse(Files.exists(saveDirectory.resolve("manual.sav")));
            assertFalse(Files.exists(saveDirectory.resolve("auto.sav")));
            probe(reset);
            SaveFile.write(saveDirectory.resolve("manual.sav"), reset.snapshot());
        }
        assertFalse(Files.exists(saveDirectory));
    }

    @Test void simultaneousRunsAndProductionSaveRemainIndependent() throws Exception {
        var normalBundle = StoryContentBundle.load((Path) null);
        var normal = GameSession.forChapter(normalBundle.base(), normalBundle.chapter());
        normal.newGame();
        var normalSnapshot = normal.snapshot();
        Path normalSlot = directory.resolve("manual.sav");
        SaveFile.write(normalSlot, normalSnapshot);
        byte[] before = Files.readAllBytes(normalSlot);
        try (var first = new IsolatedStoryRun(DebugRoomLauncher.content());
             var second = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            assertNotEquals(first.saveDirectory(), second.saveDirectory());
            var untouched = second.session().snapshot();
            probe(first.session());
            SaveFile.write(first.saveDirectory().resolve("manual.sav"), first.session().snapshot());
            assertFalse(Files.exists(second.saveDirectory().resolve("manual.sav")));
            assertEquals(untouched, second.session().snapshot());
            assertThrows(IllegalArgumentException.class, () -> normal.restore(first.session().snapshot()));
            assertThrows(IllegalArgumentException.class, () -> second.session().restore(normalSnapshot));
            first.reset();
            assertEquals(untouched, second.session().snapshot());
        }
        assertArrayEquals(before, Files.readAllBytes(normalSlot));
        assertEquals(normalSnapshot, normal.snapshot());
    }

    @Test void resetCannotInterruptAnActiveDialogue() throws Exception {
        try (var run = new IsolatedStoryRun(DebugRoomLauncher.content())) {
            interact(run.session());
            assertNotNull(run.session().runtime().dialogue());
            assertThrows(IllegalStateException.class, run::reset);
            confirm(run.session());
            assertTrue(run.session().canSave());
            run.reset();
            assertFalse(run.session().runtime().progress().flag("debug_probe_seen"));
        }
    }

    private static void interact(GameSession game) {
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    private static void confirm(GameSession game) {
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        for (int i = 0; i < 10 && !game.canSave(); i++) {
            game.update(.01, RuntimeCoordinator.Input.NONE);
        }
    }

    private static void probe(GameSession game) {
        interact(game);
        assertNotNull(game.runtime().dialogue());
        var colored = UiRichText.dialogue(game.runtime().dialogue().text());
        assertEquals("这里用于重复测试真实引擎。关闭对白后按 R 重置。", colored.plainText());
        assertTrue(colored.spans().contains(new UiRichText.Span("重复测试真实引擎", UiRichText.Tone.YELLOW)));
        assertTrue(colored.spans().contains(new UiRichText.Span("R", UiRichText.Tone.GREEN)));
        assertFalse(game.canSave());
        confirm(game);
        assertTrue(game.canSave());
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        assertEquals(0, game.silver());
    }
}
