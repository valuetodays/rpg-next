package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PlaytestWordingTest {
    @TempDir Path root;

    private record Line(String speaker, String oldText, String newText) {}
    private record Cue(String event, int step, Line line) {}
    private static final Line JOIN = new Line("柳清禾",
        "那我就放心些了。许兄说的渡口，我也想去看看。一起走吧。", "那我就放心些了。昨夜的事，我也想查个明白。一起走吧。");
    private static final Line ROPE = new Line("沈舟",
        "昨夜渡口的缆绳被人割断了。", "渡口的缆绳像是被人割断的。昨夜你们去过那儿吗？");
    private static final Line RIVER = new Line("沈舟",
        "昨夜渡口有人受了伤。两位可曾见过？", "昨夜有个人沿着河岸跑。两位可曾见过他？");
    private static final Line STAMP = new Line("柳清禾",
        "仓房里这张包装纸，是药铺的红印。", "这张包装纸上的红印，倒像是那家药铺的。");
    private static final Line CARE = new Line("柳清禾",
        "你的伤还需养些日子。药铺经营者答应协助联系当地医者。", "你这伤还得养些日子。住店、复诊，身上的钱够用吗？");

    // Independent expectations. Do not derive the allowed script differences from the patch file.
    private static final List<Cue> CUES = List.of(
        new Cue("M03/next_day_visit", 18, JOIN),
        new Cue("M05/warehouse_battle_both", 10, ROPE),
        new Cue("M05/warehouse_battle_dock", 10, ROPE),
        new Cue("M05/warehouse_battle_both", 16, STAMP),
        new Cue("M05/warehouse_battle_pharmacy", 12, STAMP),
        new Cue("M05/warehouse_battle_both", 18, RIVER),
        new Cue("M05/warehouse_battle_dock", 14, RIVER),
        new Cue("M05/warehouse_battle_pharmacy", 14, RIVER),
        new Cue("M05/warehouse_battle_none", 10, RIVER),
        new Cue("M02/care_arrangement", 3, CARE));

    static void expectWording(List<String> expected) {
        for (var cue : CUES) {
            String key = "map." + cue.event().replace("/", ".event.") + ".action." + cue.step() + ".text=";
            int index = expected.indexOf(key + cue.line().oldText());
            assertTrue(index >= 0, key);
            expected.set(index, key + cue.line().newText());
        }
    }

    @Test void fourRoutesShowOnlyTheEvidenceAvailableAtThatPoint() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        for (String route : List.of("none", "dock", "pharmacy", "both")) {
            var seen = new ArrayList<Cue>();
            ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve(route), route, (game, restored) -> {
                var runtime = game.runtime();
                var event = runtime.activeEvent();
                var say = runtime.dialogue();
                if (event == null || say == null) {
                    return;
                }
                String key = runtime.map().id() + "/" + event.eventId();
                for (var cue : CUES) {
                    if (key.equals(cue.event()) && event.actionIndex() + 1 == cue.step()) {
                        assertEquals(cue.line().speaker(), say.speaker());
                        assertEquals(cue.line().newText(), say.text());
                        if (cue.line() == ROPE) {
                            assertTrue(runtime.progress().flag("dock_investigated"));
                        }
                        if (cue.line() == STAMP) {
                            assertTrue(runtime.progress().flag("pharmacy_investigated"));
                            assertFalse(runtime.progress().flag("warehouse_packaging_investigated"));
                        }
                        if (!seen.contains(cue)) {
                            seen.add(cue);
                        }
                    }
                }
            });
            assertEquals(CUES.stream().filter(c -> !c.event().startsWith("M05/")
                || c.event().equals("M05/warehouse_battle_" + route)).toList(), seen, route);
            System.out.println("F36 " + route + " verified=" + seen.size());
        }
    }

    @Test void staleWrongSpeakerDuplicateAndNonSayCannotPartiallyPatch() throws Exception {
        String prefix = "map.M01.event.test.action.";
        String first = prefix + "1.";
        String second = prefix + "2.";
        String source = first + "type=SAY\n" + first + "speaker=甲\n" + first + "text=原文\n"
            + second + "type=SAY\n" + second + "speaker=乙\n" + second + "text=旧句\n";
        var path = Files.writeString(root.resolve("sample"), source);
        String valid = first + "text=甲|原文|新文";
        String last = second + "text=乙|旧句|新句";
        for (String invalid : List.of(valid, last.replace("乙", "甲"), last.replace("旧句", "别句"),
                last.replace("新句", "<y>标记</y>"), last.replace("新句", ""), last.replace(".2.", ".3."))) {
            assertThrows(IOException.class, () -> IntegratedPlaytest.reviseDialogue(path, List.of(valid, invalid)));
            assertEquals(source, Files.readString(path));
        }
        for (String bad : List.of(source.replace(second + "type=SAY", second + "type=SHOW_PROP"),
                source + first + "text=另一句\n")) {
            Files.writeString(path, bad);
            assertThrows(IOException.class, () -> IntegratedPlaytest.reviseDialogue(path, List.of(valid, last)));
            assertEquals(bad, Files.readString(path));
        }
    }

    @Test void sharedInsertFlagsEveryWarehouseWordingReference() throws Exception {
        var editor = new StoryCompose(null, StoryComposeTest.layout());
        var result = editor.expand(StoryComposeTest.insert(editor.draft()), root);
        var references = Files.readAllLines(result.resolve("references.txt")).stream()
            .filter(row -> row.startsWith("REVIEW playtest/wording.properties:")).toList();
        assertEquals(8, references.size());
        for (var cue : CUES) {
            if (cue.event().startsWith("M05/")) {
                String suffix = " " + cue.event() + "#" + cue.step() + " MOVED candidate=" + (cue.step() + 1);
                assertTrue(references.stream().anyMatch(row -> row.endsWith(suffix)), suffix);
            }
        }
    }
}
