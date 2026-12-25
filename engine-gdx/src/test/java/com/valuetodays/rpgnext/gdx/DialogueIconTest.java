package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DialogueIconTest {
    @Test void iconTokensRetainColorsAndTextWithoutEvaluatingLiteralMarkup() {
        var text = UiRichText.dialogue("甲<icon:coin><r>乙<icon:medicine>丙</r><icon:quest>[RED]丁");
        assertEquals("甲[银两]乙[药品]丙[任务][RED]丁", text.plainText());
        assertEquals(List.of(DialogueIcon.COIN, DialogueIcon.MEDICINE, DialogueIcon.QUEST),
            text.spans().stream().filter(s -> s.icon() != null).map(UiRichText.Span::icon).toList());
        assertEquals("甲[#f0d18a]\uE100[][#ff9b92]乙[][#ff9b92]\uE101[][#ff9b92]丙[]"
            + "[#8ec7ff]\uE102[][[RED]丁", text.markup());
        var chars = new LinkedHashSet<Character>();
        StoryFont.addAction(chars, new Say("甲", "甲<icon:coin><icon:medicine><icon:quest>乙"));
        assertTrue(chars.containsAll(List.of('\uE100', '\uE101', '\uE102', '甲', '乙')));
        assertEquals("甲<未知>乙", UiRichText.dialogue("甲<未知>乙").plainText());
    }

    @Test void malformedOrUnknownIconAndRawInternalGlyphReject() {
        for (String invalid : List.of("<icon:missing>", "<icon:>", "<icon:coin", "<icon>",
            "<icon coin>", "</icon:coin>", "<icon:COIN>", "甲\uE100", "<r><icon:coin>")) {
            assertThrows(IllegalArgumentException.class, () -> UiRichText.dialogue(invalid), invalid);
        }
    }

    @Test void actualGlyphLayoutAndCacheTreatIconsAsOneAtomicGlyphOnTheirOwnPage() {
        var data = new BitmapFont.BitmapFontData();
        data.lineHeight = 20;
        data.capHeight = 15;
        data.down = -20;
        data.spaceXadvance = 5;
        data.markupEnabled = true;
        var font = new BitmapFont(data, new TextureRegion(), false);
        try {
            for (char ch : "H甲乙丙丁".toCharArray()) {
                var glyph = new BitmapFont.Glyph();
                glyph.id = ch;
                glyph.width = 9;
                glyph.height = 15;
                glyph.yoffset = -17;
                glyph.xadvance = 10;
                data.setGlyph(ch, glyph);
            }
            var icons = List.of(DialogueIcon.COIN, DialogueIcon.MEDICINE, DialogueIcon.QUEST);
            DialogueIconAtlas.installMetrics(data, icons, 1);
            font.getRegions().add(new TextureRegion());
            var text = UiRichText.dialogue("甲<icon:coin>乙\n<r>丙<icon:medicine>丁</r><icon:quest>");
            for (float scale : List.of(1f, .5f)) {
                data.setScale(scale);
                var layout = new GlyphLayout(font, text.markup(), Color.WHITE, 30 * scale, Align.left, true);
                assertEquals(7, layout.glyphCount);
                assertTrue(layout.height > data.capHeight);
                assertTrue(layout.width <= 30 * scale + .01f);
                var ids = new java.util.ArrayList<Integer>();
                for (var run : layout.runs) {
                    for (var glyph : run.glyphs) {
                        if (glyph.page == 1) {
                            ids.add(glyph.id);
                        }
                    }
                }
                assertEquals(List.of((int)'\uE100', (int)'\uE101', (int)'\uE102'), ids);
                font.getCache().clear();
                font.getCache().addText(layout, 0, 100);
                assertEquals(3 * 20, font.getCache().getVertexCount(1));
                assertEquals(4 * 20, font.getCache().getVertexCount(0));
                assertEquals(data.getGlyph('H').yoffset, data.getGlyph('\uE100').yoffset);
                assertEquals(15, data.getGlyph('\uE100').height);
                assertEquals(17, data.getGlyph('\uE100').xadvance);
            }
        } finally {
            font.dispose();
        }
    }

    @Test void originalMasksHaveDistinctVisiblePixelsAndTransparentCellPadding() {
        GdxNativesLoader.load();
        var atlas = DialogueIconAtlas.masks(List.of(DialogueIcon.COIN, DialogueIcon.MEDICINE, DialogueIcon.QUEST), 16);
        try {
            assertEquals(54, atlas.getWidth());
            assertEquals(18, atlas.getHeight());
            var silhouettes = new java.util.HashSet<String>();
            for (int cell = 0; cell < 3; cell++) {
                var mask = new StringBuilder();
                int visible = 0;
                for (int y = 0; y < 18; y++) {
                    for (int x = 0; x < 18; x++) {
                        boolean opaque = (atlas.getPixel(cell * 18 + x, y) & 255) != 0;
                        if (x == 0 || x == 17 || y == 0 || y == 17) {
                            assertFalse(opaque, "Cell padding must be transparent");
                        }
                        if (opaque) {
                            visible++;
                        }
                        mask.append(opaque ? '1' : '0');
                    }
                }
                assertTrue(visible > 20);
                assertTrue(silhouettes.add(mask.toString()));
            }
        } finally {
            atlas.dispose();
        }
    }
}
