package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class WarehouseHighlightTest {
    private static final String PREFIX = "交代这件事的人说，信若送到叶怀舟手里，就会有人";
    private static final String CLUE = "重新去找那些藏起来的人";
    private static final String MARKED = PREFIX + "<y>" + CLUE + "</y>。";
    private static final Map<String, Integer> STEPS = Map.of("both", 65, "dock", 59, "pharmacy", 59, "none", 53);
    @TempDir Path root;

    @Test void onlyFourTextRowsChangeAndAllRoutesActuallyPresentTheClue() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var trial = Files.readAllLines(root.resolve("new").resolve(bundle.manifest().chapter()));
        var original = root.resolve("original");
        var baseline = QuestHandoffTest.presentationCandidate(original);
        var expected = Files.readAllLines(original.resolve(baseline.manifest().chapter()));
        PlaytestWordingTest.expectWording(expected);
        for (var entry : STEPS.entrySet()) {
            String route = entry.getKey();
            String eventId = "warehouse_battle_" + route;
            String key = "map.M05.event." + eventId + ".action." + entry.getValue() + ".text=";
            int index = expected.indexOf(key + PREFIX + CLUE + "。");
            assertTrue(index >= 0, key);
            expected.set(index, key + MARKED);

            var seen = new HashSet<Integer>();
            ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve(route), route, (session, restored) -> {
                var runtime = session.runtime();
                var event = runtime.activeEvent();
                var line = runtime.dialogue();
                if (event == null || line == null || !event.eventId().equals(eventId)) {
                    return;
                }
                if (line.text().contains(CLUE)) {
                    assertEquals("持棍棒的男子", line.speaker());
                    assertEquals(MARKED, line.text());
                    seen.add(event.actionIndex() + 1);
                }
            });
            assertEquals(Set.of(entry.getValue()), seen, route);
        }
        assertEquals(expected, trial);
    }

    @Test void glyphLayoutRestoresWhiteForPeriodAtNormalWidthAndAcrossWraps() {
        var rich = UiRichText.dialogue(MARKED);
        assertEquals(PREFIX + CLUE + "。", rich.plainText());
        assertEquals(List.of(UiRichText.plain(PREFIX), new UiRichText.Span(CLUE, UiRichText.Tone.YELLOW),
            UiRichText.plain("。")), rich.spans());
        var data = new BitmapFont.BitmapFontData();
        data.lineHeight = 26;
        data.capHeight = 20;
        data.down = -26;
        data.spaceXadvance = 10;
        data.markupEnabled = true;
        var font = new BitmapFont(data, new TextureRegion(), false);
        try {
            for (char ch : rich.plainText().toCharArray()) {
                var glyph = new BitmapFont.Glyph();
                glyph.id = ch;
                glyph.width = 22;
                glyph.height = 20;
                glyph.xadvance = 23;
                data.setGlyph(ch, glyph);
            }
            for (int width : new int[]{872, 160}) {
                var layout = new GlyphLayout(font, rich.markup(), Color.WHITE, width, Align.left, true);
                var plain = new GlyphLayout(font, rich.plainText(), Color.WHITE, width, Align.left, true);
                assertEquals(rich.plainText().length(), layout.glyphCount);
                assertEquals(plain.height, layout.height, .001f);
                assertEquals(plain.width, layout.width, .001f);
                assertArrayEquals(new int[]{0, Color.WHITE.toIntBits(), PREFIX.length(),
                    Color.valueOf("f0d18a").toIntBits(), PREFIX.length() + CLUE.length(), Color.WHITE.toIntBits()},
                    layout.colors.toArray());
                if (width == 160) {
                    assertTrue(layout.runs.size > 1);
                }
            }
        } finally {
            font.dispose();
        }
    }

    @Test void staleDuplicateAndNonDialogueTargetsLeaveScriptUntouched() throws Exception {
        String source = "a.type=SAY\na.text=甲乙\nb.type=SHOW_PROP\nb.text=甲乙\n";
        Path chapter = Files.writeString(root.resolve("script.properties"), source);
        String valid = "a.text=甲<y>乙</y>";
        for (String bad : List.of(valid, "a.text=甲<y>丙</y>", "b.text=甲<y>乙</y>", "c.text=甲<y>乙</y>")) {
            assertThrows(IOException.class, () -> IntegratedPlaytest.highlightDialogue(chapter, List.of(valid, bad)));
            assertEquals(source, Files.readString(chapter));
        }
        assertThrows(IOException.class, () -> IntegratedPlaytest.highlightDialogue(chapter, List.of("a.text=甲<y>丙</y>")));
        assertEquals(source, Files.readString(chapter));
    }
}
