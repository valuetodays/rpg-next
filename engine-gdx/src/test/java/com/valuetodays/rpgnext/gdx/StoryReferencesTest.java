package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class StoryReferencesTest {
    @TempDir Path root;

    @Test void sharedInsertLocatesFourHighlightsAndPossibleHandwrittenCallers() throws Exception {
        var editor = new StoryCompose(null, StoryComposeTest.layout());
        var docs = Files.createDirectories(root.resolve("docs"));
        var tests = Files.createDirectories(root.resolve("engine-gdx/src/test"));
        Files.writeString(docs.resolve("review.md"), "# Review\nM05/warehouse_battle_both#65\n");
        Files.writeString(tests.resolve("Trial.java"), "// warehouse_battle_none\n");
        var draft = StoryComposeTest.insert(editor.draft());
        var output = editor.expand(draft, root, root);
        var report = Files.readAllLines(output.resolve("references.txt"));
        var highlights = report.stream().filter(s -> s.startsWith("REVIEW playtest/highlights")).toList();
        assertEquals(List.of(
            "REVIEW playtest/highlights.properties:1 M05/warehouse_battle_both#65 MOVED candidate=66",
            "REVIEW playtest/highlights.properties:2 M05/warehouse_battle_dock#59 MOVED candidate=60",
            "REVIEW playtest/highlights.properties:3 M05/warehouse_battle_pharmacy#59 MOVED candidate=60",
            "REVIEW playtest/highlights.properties:4 M05/warehouse_battle_none#53 MOVED candidate=54"), highlights);
        assertTrue(report.contains("POSSIBLE docs/review.md:2"));
        assertTrue(report.contains("POSSIBLE engine-gdx/src/test/Trial.java:1"));
        assertTrue(report.contains("SKIPPED engine-core/src/test"));
        assertTrue(report.stream().anyMatch(s -> s.startsWith("REVIEW playtest/dialogue.properties:")));
        assertTrue(report.stream().anyMatch(s -> s.startsWith("REVIEW c3-d/bindings.csv:")));
        assertEquals(report, Files.readAllLines(editor.expand(draft, root, root).resolve("references.txt")));
    }

    @Test void sameSpeakerEditCannotPassAsUnchanged() throws Exception {
        var editor = new StoryCompose(null, StoryComposeTest.layout());
        assertEquals("", Files.readString(editor.expand(editor.draft(), root).resolve("references.txt")));
        String edit = editor.draft().replace("重新去找那些藏起来的人", "再找人");
        var lines = Files.readAllLines(editor.expand(edit, root).resolve("references.txt"));
        assertEquals(4, lines.stream().filter(s -> s.startsWith("REVIEW playtest/highlights")
            && s.endsWith("EDITED_OR_REMOVED")).count());
    }

    @Test void deletionDuplicateAndMissingTargetNeverSuggestArbitrarySteps() {
        var line = new Say("甲", "原句", null, null);
        var next = new Say("甲", "下一句", null, null);
        var deletion = new StoryReferences.Change(List.of(line, next), List.of(next));
        assertEquals("EDITED_OR_REMOVED", deletion.impact(1));
        assertEquals("MOVED candidate=1", deletion.impact(2));
        assertEquals("UNRESOLVED", deletion.impact(3));
        assertEquals("AMBIGUOUS", new StoryReferences.Change(List.of(line), List.of(line, line)).impact(1));
        assertEquals("AMBIGUOUS", new StoryReferences.Change(List.of(line, line), List.of(line)).impact(2));
    }
}
