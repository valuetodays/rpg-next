package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.SaveFile;
import java.io.IOException;
import java.nio.channels.ClosedByInterruptException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class SaveInterruptionTest {
    @Test void interruptedChannelAndFailedReplacementProtectBothSlots(@TempDir Path root) throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load((Path) null));
        var initial = p.game.snapshot();
        Path manual = SaveFile.slot(root, false, true, true);
        Path auto = SaveFile.slot(root, true, true, true);
        SaveFile.write(manual, initial);
        SaveFile.write(auto, initial);
        byte[] original = Files.readAllBytes(manual);
        byte[] automatic = Files.readAllBytes(auto);
        p.openInvestigation();
        var later = p.game.snapshot();
        assertNotEquals(initial, later);

        var error = new AtomicReference<Throwable>();
        var writer = Thread.ofPlatform().start(() -> {
            Thread.currentThread().interrupt();
            try {
                SaveFile.write(manual, later);
            } catch (Throwable failure) {
                error.set(failure);
            }
        });
        writer.join();
        assertInstanceOf(ClosedByInterruptException.class, error.get());
        assertArrayEquals(original, Files.readAllBytes(manual));
        assertEquals(initial, SaveFile.read(manual));

        var blocked = Files.createDirectory(root.resolve("occupied.sav"));
        var marker = Files.writeString(blocked.resolve("retain"), "untouched");
        assertThrows(IOException.class, () -> SaveFile.write(blocked, later));
        assertEquals("untouched", Files.readString(marker));
        assertThrows(IOException.class, () -> SaveFile.write(marker.resolve("invalid.sav"), later));
        assertEquals(later, p.game.snapshot());
        assertArrayEquals(original, Files.readAllBytes(manual));
        for (int i = 0; i < 32; i++) {
            var expected = i % 2 == 0 ? initial : later;
            SaveFile.write(manual, expected);
            assertEquals(expected, SaveFile.read(manual));
        }
        p.game.restore(SaveFile.read(manual));
        assertEquals(later, p.game.snapshot());
        assertArrayEquals(automatic, Files.readAllBytes(auto));
        p.game.restore(SaveFile.read(auto));
        assertEquals(initial, p.game.snapshot());
        try (var paths = Files.list(root)) {
            assertFalse(paths.anyMatch(path -> path.getFileName().toString().startsWith(".rpg-save-")));
        }
        System.out.println("F40 interrupted=1 rejected=2 replacements=32 recovered=2 temporary=0");
    }
}
