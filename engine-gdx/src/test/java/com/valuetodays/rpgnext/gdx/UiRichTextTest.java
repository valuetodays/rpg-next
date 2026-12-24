package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.gdx.UiRichText.*;
import static org.junit.jupiter.api.Assertions.*;

class UiRichTextTest {
    @Test void plainTextAndLiteralLibGdxBracketsRemainLiteral() {
        var text = dialogue("普通对白 [RED] <未知>\n第二行");
        assertEquals("普通对白 [RED] <未知>\n第二行", text.plainText());
        assertEquals("普通对白 [[RED] <未知>\n第二行", text.markup());
        assertEquals(List.of(plain(text.plainText())), text.spans());
    }

    @Test void multipleAndNestedColorTagsRestoreParentAndDefaultColor() {
        var text = dialogue("甲<y>乙<r>丙</r>丁</y><g>戊</g><b>己</b>庚");
        assertEquals("甲乙丙丁戊己庚", text.plainText());
        assertEquals(List.of(plain("甲"), new Span("乙", Tone.YELLOW), new Span("丙", Tone.RED),
            new Span("丁", Tone.YELLOW), new Span("戊", Tone.GREEN), new Span("己", Tone.BLUE), plain("庚")),
            text.spans());
        assertEquals("甲[#f0d18a]乙[][#ff9b92]丙[][#f0d18a]丁[][#86d9a0]戊[][#8ec7ff]己[]庚", text.markup());
    }

    @Test void knownUnclosedOrMismatchedTagsAreRejected() {
        for (String invalid : List.of("<r>甲", "甲</g>", "<r>甲</y>", "<r><b>甲</r></b>")) {
            assertThrows(IllegalArgumentException.class, () -> dialogue(invalid), invalid);
        }
        assertEquals("", dialogue("<r></r>").plainText());
    }

    @Test void actualGlyphLayoutWrapsColoredTextAtSameWidthAndRetainsColorAcrossRows() {
        // Supply CPU-only font metrics after construction, deliberately no GPU texture.
        var data = new BitmapFont.BitmapFontData();
        data.lineHeight = 20;
        data.capHeight = 15;
        data.down = -20;
        data.spaceXadvance = 5;
        data.markupEnabled = true;
        var font = new BitmapFont(data, new TextureRegion(), false);
        try {
            for (char ch : "甲乙丙丁戊己".toCharArray()) {
                var glyph = new BitmapFont.Glyph();
                glyph.id = ch;
                glyph.width = 9;
                glyph.height = 15;
                glyph.xadvance = 10;
                data.setGlyph(ch, glyph);
            }
            var text = dialogue("甲<y>乙丙丁戊</y>己");
            var colored = new GlyphLayout(font, text.markup(), Color.WHITE, 30, Align.left, true);
            var plain = new GlyphLayout(font, text.plainText(), Color.WHITE, 30, Align.left, true);
            assertEquals(6, colored.glyphCount);
            assertEquals(plain.glyphCount, colored.glyphCount);
            assertEquals(plain.width, colored.width, .001f);
            assertEquals(plain.height, colored.height, .001f);
            assertTrue(colored.runs.size > 1);
            assertEquals(6, colored.colors.size);
            assertEquals(1, colored.colors.get(2));
            assertEquals(Color.valueOf("f0d18a").toIntBits(), colored.colors.get(3));
            assertEquals(5, colored.colors.get(4));
            assertEquals(Color.WHITE.toIntBits(), colored.colors.get(5));
        } finally {
            font.dispose();
        }
    }
}
