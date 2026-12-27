package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LegacySaveBytesTest {
    // Fixed independently of the encoder. Keep this sample unchanged when adding new layouts.
    static final String V4 = "5250474e0000000400014d000000010006706c6179657200000001000000020002555000"
        + "00000000000000000000000000000000000000000000010006636861725f610000000000"
        + "000003000000000000000000000000000000000000000000000007000000020000000000"
        + "00000000000000000000000000000900000000";

    static GameSave sample() {
        var world = new RuntimeCoordinator.Snapshot("M", Map.of("player", new TilePosition(1, 2)),
            Map.of("player", Direction.UP), Map.of(), Set.of(), Set.of());
        var person = new GameSave.Person(3, Attributes.ZERO, 7, 2, Set.of(), Map.of());
        return new GameSave(world, Map.of("char_a", person), Inventory.empty(), 9);
    }

    @Test void frozenV4PayloadAndChecksumMatchWriterAndReader(@TempDir Path root) throws Exception {
        var path = root.resolve("v4.sav");
        SaveFile.write(path, sample());
        var bytes = Files.readAllBytes(path);
        var expected = HexFormat.of().parseHex(V4);
        assertEquals(expected.length + 32, bytes.length);
        assertArrayEquals(expected, Arrays.copyOf(bytes, expected.length));
        assertArrayEquals(MessageDigest.getInstance("SHA-256").digest(expected),
            Arrays.copyOfRange(bytes, expected.length, bytes.length));
        assertEquals(sample(), SaveFile.read(path));
    }
}
