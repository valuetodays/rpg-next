package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class VariableSaveTest {
    @TempDir Path root;

    private static GameSave sample(Map<String, Integer> variables) {
        var legacy = LegacySaveBytesTest.sample();
        var w = legacy.world();
        var world = new RuntimeCoordinator.Snapshot(w.mapId(), w.positions(), w.facing(), w.flags(),
            w.completedOnce(), w.completedPerLoad(), w.worldNpcs(), w.localRoutines(), variables);
        return new GameSave(world, legacy.characters(), legacy.bag(), legacy.silver(),
            List.of(new GameSave.LeaderScope("scene", "char_a")));
    }

    @Test void v5AppendsAfterScopesWithSortedKeysAndIncludesZero() throws Exception {
        var file = root.resolve("values.sav");
        var save = sample(Map.of("z", Integer.MIN_VALUE, "a", 0));
        SaveFile.write(file, save);
        assertEquals(save, SaveFile.read(file));
        byte[] all = Files.readAllBytes(file);
        var hex = HexFormat.of().formatHex(all, 0, all.length - 32);
        assertTrue(hex.startsWith("5250474e00000005"));
        assertTrue(hex.endsWith("000000020001610000000000017a80000000"), hex);
        SaveFile.write(file, SaveFile.read(file));
        assertArrayEquals(all, Files.readAllBytes(file));
    }

    private Path signed(int version, String suffix) throws Exception {
        String raw = LegacySaveBytesTest.V4;
        byte[] payload = HexFormat.of().parseHex(raw.substring(0, 8) + "%08x".formatted(version)
            + raw.substring(16) + suffix);
        var file = root.resolve("signed.sav");
        try (var out = Files.newOutputStream(file)) {
            out.write(payload);
            out.write(MessageDigest.getInstance("SHA-256").digest(payload));
        }
        return file;
    }

    @Test void validChecksumDoesNotBypassStructuralValidation() throws Exception {
        for (String hex : List.of("", "00000000", "ffffffff", "00001001", "00000001000161",
                "0000000100014100000000", "000000020001610000000000016100000001",
                "000000010001610000000000")) {
            var file = signed(5, hex);
            var ex = assertThrows(IOException.class, () -> SaveFile.read(file), hex);
            assertNotEquals("Save integrity check failed", ex.getMessage());
        }
        for (int version : List.of(4, 6)) {
            var file = signed(version, "0000000100016100000000");
            assertThrows(IOException.class, () -> SaveFile.read(file));
        }
    }

    @Test void limitIsInclusiveAndChecksumStillProtectsTheLastValue() throws Exception {
        var values = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < 4096; i++) {
            values.put("v" + i, i);
        }
        var file = root.resolve("limit.sav");
        SaveFile.write(file, sample(values));
        assertEquals(values, SaveFile.read(file).world().variables());
        values.put("extra", 1);
        assertThrows(IllegalArgumentException.class, () -> sample(values));
        var bytes = Files.readAllBytes(file);
        bytes[bytes.length - 33] ^= 1;
        Files.write(file, bytes);
        assertEquals("Save integrity check failed", assertThrows(IOException.class, () -> SaveFile.read(file)).getMessage());
    }

    @Test void removingAnOldNpcAnchorDoesNotDropStoryVariables() {
        var player = new TilePosition(0, 0);
        var npc = new TilePosition(1, 0);
        var map = new EventMap("field", new CollisionMap(new TileMap(3, 3, 32), Set.of()),
            player, Map.of(), Map.of(), List.of());
        var catalog = new EventCatalog(Map.of("field", map));
        var relocation = new StaticNpcRelocations(List.of(
            new StaticNpcRelocations.Rule("field", "old", npc, "home", Set.of())));
        var old = new RuntimeCoordinator.Snapshot("field", Map.of("player", player, "old", npc),
            Map.of("player", Direction.UP, "old", Direction.DOWN), Map.of(), Set.of(), Set.of(),
            Map.of(), Map.of(), Map.of("visits", 2));
        var current = relocation.normalize(catalog, old);
        assertEquals(old.variables(), current.variables());
        assertEquals(Set.of("player"), current.positions().keySet());
        assertTrue(old.positions().containsKey("old"));
    }

    @Test void firstUpgradeLeavesBothOriginalsAndCorruptionNeverFallsBack() throws Exception {
        for (boolean auto : List.of(true, false)) {
            var path = SaveFile.slot(root, auto, false, true);
            SaveFile.write(path, LegacySaveBytesTest.sample());
            var original = Files.readAllBytes(path);
            assertEquals(path, SaveFile.slot(root, auto, true, false));
            var next = SaveFile.slot(root, auto, true, true);
            assertNotEquals(path, next);
            SaveFile.write(next, sample(Map.of("visits", 0)));
            assertEquals(next, SaveFile.slot(root, auto, true, false));
            Files.write(next, new byte[0]);
            assertThrows(IOException.class, () -> SaveFile.read(SaveFile.slot(root, auto, true, false)));
            assertArrayEquals(original, Files.readAllBytes(SaveFile.slot(root, auto, false, false)));
        }
    }
}
