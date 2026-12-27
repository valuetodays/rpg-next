package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class IntegratedPlaytestTest {
    @TempDir Path root;

    @Test void previousArtReceivesCurrentScriptAndOriginalStaysIntact() throws Exception {
        var next = assembled(root);
        var p = new ChapterOnePlaythroughTest.Playthrough(next);
        p.openInvestigation();
    }

    static StoryContentBundle assembled(Path root) throws Exception {
        var paths = IntegratedPlaytest.candidates(root.resolve("含 空格"), null);
        Path source = paths.get(2);
        assertTrue(source.toString().contains("09c3-c"));
        Files.createDirectories(source.getParent());
        var old = QuestHandoffTest.candidate(source);
        assertEquals(List.of(source), IntegratedPlaytest.candidates(root, source.getParent().toString()));
        assertEquals(List.of(source), IntegratedPlaytest.candidates(root, source.toString()));
        Path chapter = source.resolve(old.manifest().chapter());
        Files.writeString(chapter, "obsolete");
        var sha = MessageDigest.getInstance("SHA-256");
        var inventory = new java.util.ArrayList<String>();
        for (String row : IntegratedPlaytest.inventory()) {
            assertTrue(row.matches("[0-9a-f]{64} [a-zA-Z0-9_./-]+[.]png"));
            String name = row.substring(65);
            byte[] image = Files.readAllBytes(source.resolve(name));
            inventory.add(HexFormat.of().formatHex(sha.digest(image)) + " " + name);
        }
        assertEquals(51, inventory.size());
        var next = IntegratedPlaytest.assemble(root.resolve("new"), paths, inventory);
        assertEquals("chapter-01-integrated-01", next.manifest().revision());
        assertEquals("obsolete", Files.readString(chapter));
        return next;
    }

    @Test void damagedCandidateCannotMixWithAnotherOrFallbackToBundled() throws Exception {
        var paths = IntegratedPlaytest.candidates(root, "");
        var rows = List.of("0".repeat(64) + " a.png");
        Files.createDirectories(paths.getFirst());
        Files.writeString(paths.getFirst().resolve("a.png"), "bad");
        Path output = root.resolve("new");
        var error = assertThrows(IOException.class, () -> IntegratedPlaytest.installArt(paths, rows, output));
        assertTrue(error.getMessage().contains("SHA-256 for a.png"));
        assertFalse(Files.exists(output));
    }
}
