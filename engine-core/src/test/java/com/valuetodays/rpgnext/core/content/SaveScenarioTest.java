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

    @Test void externalNpcCrossingCommandsAndDiskRoundTrip() throws Exception {
        String raw;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            raw = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String slots = "\nmap.village.actor.elder.worldNpc=char_zz:HOME\n"
            + "map.trail.actor.watcher.worldNpc=char_zz:VISIT\n";
        String route = "village/4,2/trail/4,2/UP";
        String routine = "map.village.actor.elder.routine=WAIT:0.25;CROSS:" + route + "\n";
        var g = new GameSession(ContentLoader.load(new java.io.StringReader(raw + slots + routine)));
        g.newGame();
        for (int i = 0; i < 10; i++) {
            g.update(.1, RuntimeCoordinator.Input.NONE);
        }
        var saved = g.snapshot();
        assertEquals("village", saved.world().mapId());
        assertEquals("trail", saved.world().worldNpcs().get("char_zz").mapId());
        assertFalse(saved.world().positions().containsKey("elder"));
        var path = directory.resolve("crossing-session.sav");
        SaveFile.write(path, saved);
        g.newGame();
        g.restore(SaveFile.read(path));
        assertEquals(saved, g.snapshot());

        String scene = raw.replace("map.village.event.briefing.lock=PARTICIPANTS", "map.village.event.briefing.lock=ALL")
            .replace("map.village.event.briefing.actions=4", "map.village.event.briefing.actions=5")
            + "\nmap.village.event.briefing.action.5.type=NPC_CROSS\n"
            + "map.village.event.briefing.action.5.identity=char_zz\n"
            + "map.village.event.briefing.action.5.route=" + route + "\n";
        assertNotNull(ContentLoader.load(new java.io.StringReader(scene + slots)));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new java.io.StringReader(
            scene.replace(route, "village/6,2/trail/4,2/UP") + slots)));
    }

    @Test void externalOffscreenReturnPausesInInventoryAndResumesAfterDisk() throws Exception {
        String raw;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            raw = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String extension = "\nmap.village.actor.elder.worldNpc=char_zz:HOME\n"
            + "map.trail.actor.watcher.worldNpc=char_zz:VISIT\n"
            + "map.village.actor.elder.routine=WAIT:0.25;CROSS:village/4,2/trail/4,2/UP\n"
            + "map.trail.actor.watcher.routine=WAIT:5;CROSS_RETURN:trail/4,2/village/4,2/LEFT\n";
        var g = new GameSession(ContentLoader.load(new java.io.StringReader(raw + extension)));
        g.newGame();
        for (int i = 0; i < 10; i++) {
            g.update(.1, RuntimeCoordinator.Input.NONE);
        }
        var saved = g.snapshot();
        assertEquals("trail", saved.world().worldNpcs().get("char_zz").mapId());
        g.openInventory();
        g.update(10, RuntimeCoordinator.Input.NONE);
        g.closeInventory();
        assertEquals(saved, g.snapshot());
        var path = directory.resolve("remote-return.sav");
        SaveFile.write(path, saved);
        g.newGame();
        g.restore(SaveFile.read(path));
        assertEquals(saved, g.snapshot());
        double remaining = saved.world().worldNpcs().get("char_zz").cursor().remaining();
        g.update(remaining + .125, RuntimeCoordinator.Input.NONE);
        assertEquals("village", g.snapshot().world().worldNpcs().get("char_zz").mapId());
        assertEquals(new TilePosition(4, 2), g.runtime().movement().position("elder"));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new java.io.StringReader(
            raw + extension.replace("WAIT:5;CROSS_RETURN", "WAIT:5;FACE:UP;CROSS_RETURN"))));
    }

    @Test void externalWorldNpcSlotsAndCurrentSessionSaveRoundTrip() throws Exception {
        String raw;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            raw = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String extension = "\nmap.village.actor.elder.worldNpc=char_zz:HOME\n"
            + "map.trail.actor.watcher.worldNpc=char_zz:VISIT\n"
            + "map.village.actor.elder.routine=WAIT:1;FACE:UP\n";
        var g = new GameSession(ContentLoader.load(new java.io.StringReader(raw + extension)));
        g.newGame();
        g.update(.25, RuntimeCoordinator.Input.NONE);
        var saved = g.snapshot();
        assertEquals("village", saved.world().worldNpcs().get("char_zz").mapId());
        assertEquals(.75, saved.world().worldNpcs().get("char_zz").cursor().remaining(), 1e-12);
        var path = directory.resolve("world-session.sav");
        SaveFile.write(path, saved);
        g.newGame();
        g.restore(SaveFile.read(path));
        assertEquals(saved, g.snapshot());
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new java.io.StringReader(
            raw + extension.replace("char_zz:VISIT", "char_zz:HOME"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new java.io.StringReader(
            raw + extension.replace("char_zz:VISIT", "char_zz:INVALID"))));
        assertThrows(IllegalArgumentException.class, () -> new GameSession(ContentLoader.load(new java.io.StringReader(
            raw + extension.replace("char_zz", "char_a")))));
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
        for (int version : List.of(1, 2, 3, SaveFile.VERSION + 1)) {
            java.nio.ByteBuffer.wrap(payload).putInt(4, version);
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(payload);
            System.arraycopy(payload, 0, all, 0, payload.length);
            System.arraycopy(digest, 0, all, payload.length, digest.length);
            Files.write(path, all);
            assertEquals("Unsupported save format",
                assertThrows(java.io.IOException.class, () -> SaveFile.read(path)).getMessage());
        }
    }

    @Test void rejectsInvalidLeaderScopeDataEvenWithValidChecksum() throws Exception {
        var initial = game().snapshot();
        var path = directory.resolve("malformed-scopes.sav");
        SaveFile.write(path, initial);
        byte[] all = Files.readAllBytes(path);
        // Current format stores the scope count and ordered UTF pairs last; initial save has zero scopes.
        byte[] prefix = java.util.Arrays.copyOf(all, all.length - 32 - Integer.BYTES);
        for (var ids : List.of(
            List.of("duplicate", "char_a", "duplicate", "char_a"),
            List.of("invalid scope", "char_a"),
            List.of("unknown", "char_missing"),
            List.of("invalid", "player"))) {
            var bytes = new java.io.ByteArrayOutputStream();
            bytes.write(prefix);
            try (var out = new java.io.DataOutputStream(bytes)) {
                out.writeInt(ids.size() / 2);
                for (String id : ids) {
                    out.writeUTF(id);
                }
            }
            byte[] payload = bytes.toByteArray();
            bytes.write(java.security.MessageDigest.getInstance("SHA-256").digest(payload));
            Files.write(path, bytes.toByteArray());
            assertThrows(java.io.IOException.class, () -> SaveFile.read(path));
        }
        for (int count : List.of(-1, 4097)) {
            var bytes = new java.io.ByteArrayOutputStream();
            bytes.write(prefix);
            try (var out = new java.io.DataOutputStream(bytes)) {
                out.writeInt(count);
            }
            byte[] payload = bytes.toByteArray();
            bytes.write(java.security.MessageDigest.getInstance("SHA-256").digest(payload));
            Files.write(path, bytes.toByteArray());
            assertThrows(java.io.IOException.class, () -> SaveFile.read(path));
        }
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

