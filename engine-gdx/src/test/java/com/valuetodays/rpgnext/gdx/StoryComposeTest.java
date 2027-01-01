package com.valuetodays.rpgnext.gdx;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class StoryComposeTest {
    @TempDir Path root;

    static List<String> layout() throws Exception {
        try (var in = Objects.requireNonNull(StoryComposeTest.class.getResourceAsStream("/f13/warehouse.segments"))) {
            return new String(in.readAllBytes(), UTF_8).lines().toList();
        }
    }

    static String insert(String draft) {
        return draft.replace("\n@dockAsk\n", "type=SAY\nspeaker=沈舟\ntext=等一下。\n\n@dockAsk\n");
    }

    private static Path chapter(Path pack) {
        return pack.resolve("content/chapter-01-map-content.properties");
    }

    @Test void unchangedExpansionKeepsTheEntirePackAndIsRepeatable() throws Exception {
        Path source = root.resolve("原始 包");
        StoryContentBundle.exportBundled(source);
        var bundle = StoryContentBundle.load(source);
        var editor = new StoryCompose(source, layout());
        Path spec = Files.write(root.resolve("布局 file.segments"), layout());
        Path draftFile = StoryCompose.execute(new String[]{"--extract", spec.toString(), source.toString()}, root);
        String draft = Files.readString(draftFile);
        assertEquals(editor.draft(), draft);
        assertEquals(7, draft.lines().filter(s -> s.startsWith("@")).count());
        assertEquals(86, draft.lines().filter(s -> s.startsWith("type=")).count());
        var first = StoryCompose.execute(new String[]{"--expand", spec.toString(), draftFile.toString(), source.toString()}, root);
        var second = editor.expand(draft, root);
        assertNotEquals(first, second);
        for (String file : bundle.manifest().files()) {
            Path generated = first.resolve("pack").resolve(file);
            assertEquals(-1L, Files.mismatch(source.resolve(file), generated), file);
            assertEquals(-1L, Files.mismatch(generated, second.resolve("pack").resolve(file)), file);
        }
        assertEquals(-1L, Files.mismatch(first.resolve("result.segments"), second.resolve("result.segments")));
        assertEquals("", Files.readString(first.resolve("review.txt")));
        assertThrows(IllegalArgumentException.class, () -> editor.expand(
            draft.replace("type=BATTLE", "type=UNSUPPORTED"), root));
        assertEquals(draft, new StoryCompose(first.resolve("pack"), layout()).draft());
        System.out.println("F29 unchanged routes=4 unique=86 expanded=320 fullPackEqual=true");
    }

    @Test void privateStepStaysLocalAndStaleDraftCannotReplaceIt() throws Exception {
        var split = layout().stream().map(line -> line.replace("opening=9", "-=1 opening=8")).toList();
        var editor = new StoryCompose(null, split);
        String draft = editor.draft();
        String first = "这里有人了。出去。";
        String edited = draft.replaceFirst("这里有人了。出去。", "有人。");
        assertNotEquals(draft, edited);
        var output = editor.expand(edited, root);
        var pack = output.resolve("pack");
        var fields = Files.readString(chapter(pack));
        for (String route : List.of("both", "dock", "pharmacy", "none")) {
            assertTrue(fields.contains("warehouse_battle_" + route + ".action.1.text="
                + (route.equals("both") ? "有人。" : first)));
        }
        var next = new StoryCompose(pack, Files.readAllLines(output.resolve("result.segments")));
        assertThrows(IllegalArgumentException.class, () -> next.expand(draft, root));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> new StoryCompose(pack, layout()))
            .getMessage().contains("SEGMENT opening#1"));
    }

    @Test void invalidDraftAndNumberedEnvironmentReferenceStopBeforeExport() throws Exception {
        var source = root.resolve("input");
        StoryContentBundle.exportBundled(source);
        var path = chapter(source);
        String supplied = Files.readString(path).replace("departure.event=M01:chapter_finish",
            "departure.event=M05 : warehouse_battle_both");
        Files.writeString(path, supplied);
        var editor = new StoryCompose(source, layout());
        String draft = editor.draft();
        var failure = assertThrows(IllegalArgumentException.class, () -> editor.expand(insert(draft), root));
        assertTrue(failure.getMessage().contains("environment.rule.departure.fromAction=16"), failure::getMessage);
        for (var bad : List.of(draft + "\n@opening\ntype=WAIT\n", draft.replace("@ending", "@unknown"),
            draft.replaceFirst("speaker=", "speaker=A\nspeaker="), draft.replace("text=", "text=\\"))) {
            assertThrows(IllegalArgumentException.class, () -> editor.expand(bad, root));
        }
        assertEquals(supplied, Files.readString(path));
        try (var entries = Files.list(root)) {
            assertEquals(List.of(source), entries.toList());
        }
    }
}
