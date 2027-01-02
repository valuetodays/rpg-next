package com.valuetodays.rpgnext.gdx;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class WarehouseReplayTest {
    @TempDir Path root;

    @Test void threeIndependentRoutesWithoutFullCheckpoint() throws Exception {
        for (String route : List.of("dock", "pharmacy", "none")) {
            String name = "warehouse-" + route + ".story";
            try (var input = Objects.requireNonNull(getClass().getResourceAsStream("/f13/" + name))) {
                var lines = new String(input.readAllBytes(), UTF_8).lines().toList();
                assertFalse(lines.stream().anyMatch(s -> s.strip().startsWith("checkpoint ")));
                assertTrue(lines.contains("enter warehouse_battle warehouse_battle_" + route));
                assertTrue(lines.contains("flag dock_investigated " + route.equals("dock")));
                assertTrue(lines.contains("flag pharmacy_investigated " + route.equals("pharmacy")));
                StoryReplay.run(name, lines, Files.createDirectory(root.resolve(route)));
            }
        }
    }

    @Test void cannotClaimAnInvestigationNotTaken() throws Exception {
        String name = "warehouse-none.story";
        try (var input = Objects.requireNonNull(getClass().getResourceAsStream("/f13/" + name))) {
            var lines = new ArrayList<>(new String(input.readAllBytes(), UTF_8).lines().toList());
            int index = lines.indexOf("flag dock_investigated false");
            lines.set(index, "flag dock_investigated true");
            var failure = assertThrows(AssertionError.class, () -> StoryReplay.run(name, lines, root));
            assertTrue(failure.getMessage().startsWith(name + ":" + (index + 1)
                + " [M05] flag dock_investigated true"), failure::getMessage);
        }
    }
}
