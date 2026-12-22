package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.item.Inventory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;

class SaveScenarioTest {
    @TempDir Path directory;

    private static GameSession game() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var g = new GameSession(ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            g.newGame();
            return g;
        }
    }

    private static void input(GameSession g, Direction direction, boolean interact, boolean confirm) {
        g.update(direction == null ? 0 : .2, new RuntimeCoordinator.Input(direction, null, interact, confirm, List.of()));
    }

    @Test void savesEquipmentLootAndDialogueProgressThenRestoresWithoutReplaying() throws Exception {
        var g = game();
        g.openInventory();
        g.equip("sword", "char_a");
        g.closeInventory();
        input(g, UP, false, false);
        input(g, RIGHT, false, false);
        input(g, RIGHT, false, false);
        input(g, DOWN, false, false);
        input(g, UP, false, false);
        input(g, null, true, false);
        input(g, null, false, false);
        assertEquals(8, g.silver());
        assertTrue(g.lootMarkers().isEmpty());
        assertTrue(g.canSave());
        var first = g.snapshot();
        var path = directory.resolve("manual.sav");
        SaveFile.write(path, first);
        assertEquals(first, SaveFile.read(path));
        g.newGame();
        g.restore(SaveFile.read(path));
        assertEquals(first, g.snapshot());
        assertEquals(13, g.hero().definition().attack());
        assertEquals(0, g.bag().count("sword"));
        input(g, null, false, false);
        input(g, null, true, false);
        assertEquals(8, g.silver());
        assertTrue(g.lootMarkers().isEmpty());
        assertEquals(new TilePosition(4, 3), g.runtime().movement().position("player"));
        assertEquals(UP, g.runtime().facing("player"));
        SaveFile.write(path, g.snapshot());
        assertEquals(first, SaveFile.read(path));
    }

    @Test void rejectsHistoricalDevelopmentSaveWithValidChecksum() throws Exception {
        var game = game();
        var path = directory.resolve("old-version.sav");
        SaveFile.write(path, game.snapshot());
        byte[] all = Files.readAllBytes(path);
        byte[] payload = java.util.Arrays.copyOf(all, all.length - 32);
        java.nio.ByteBuffer.wrap(payload).putInt(4, 1);
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(payload);
        System.arraycopy(payload, 0, all, 0, payload.length);
        System.arraycopy(digest, 0, all, payload.length, digest.length);
        Files.write(path, all);
        assertEquals("Unsupported save format",
            assertThrows(java.io.IOException.class, () -> SaveFile.read(path)).getMessage());
    }

    @Test void rejectsCorruptionAndInvalidContentWithoutReplacingCurrentGame() throws Exception {
        var g = game();
        var good = g.snapshot();
        var path = directory.resolve("manual.sav");
        SaveFile.write(path, good);
        var data = Files.readAllBytes(path);
        data[10] ^= 1;
        Files.write(path, data);
        assertThrows(java.io.IOException.class, () -> SaveFile.read(path));
        var bad = new GameSave(good.world(), good.characters(), new Inventory(Map.of("unknown", 1)), good.silver());
        assertThrows(IllegalArgumentException.class, () -> g.restore(bad));
        assertEquals(good, g.snapshot());
        input(g, RIGHT, false, false);
        input(g, null, true, false);
        assertNotNull(g.runtime().dialogue());
        assertFalse(g.canSave());
        assertThrows(IllegalStateException.class, g::snapshot);
        g.pause();
        assertFalse(g.canSave());
    }
}
