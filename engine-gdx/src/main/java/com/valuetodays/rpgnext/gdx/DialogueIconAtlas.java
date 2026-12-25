package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.List;

/** An optional generated mask page owned by the StoryFont. No system-font or emoji dependency. */
final class DialogueIconAtlas {
    private DialogueIconAtlas() {}

    static void attach(BitmapFont font, List<DialogueIcon> icons) {
        if (icons.isEmpty()) {
            return;
        }
        if (!font.ownsTexture()) {
            throw new IllegalArgumentException("Dialogue icons require an owning story font");
        }
        var data = font.getData();
        int page = font.getRegions().size;
        int size = iconSize(data);
        var pixmap = masks(icons, size);
        Texture texture = null;
        boolean retained = false;
        try {
            texture = new Texture(pixmap);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            var region = new TextureRegion(texture);
            installMetrics(data, icons, page);
            for (var icon : icons) {
                data.setGlyphRegion(data.getGlyph(icon.glyph()), region);
            }
            // BitmapFontCache supports adding pages before its next addText call (libGDX 1.14.2).
            font.getRegions().add(region);
            retained = true;
        } finally {
            pixmap.dispose();
            if (texture != null && !retained) {
                texture.dispose();
            }
        }
    }

    static int iconSize(BitmapFont.BitmapFontData data) {
        var anchor = data.getGlyph('H');
        if (anchor == null || anchor.height < 8) {
            throw new IllegalArgumentException("Missing suitable dialogue font baseline");
        }
        return anchor.height;
    }

    /** Unscaled pixel metrics, for the same line height and baseline as the existing H glyph. */
    static void installMetrics(BitmapFont.BitmapFontData data, List<DialogueIcon> icons, int page) {
        int size = iconSize(data);
        var anchor = data.getGlyph('H');
        for (int i = 0; i < icons.size(); i++) {
            var icon = icons.get(i);
            if (data.getGlyph(icon.glyph()) != null) {
                throw new IllegalArgumentException("Dialogue icon glyph collision");
            }
            var glyph = new BitmapFont.Glyph();
            glyph.id = icon.glyph();
            glyph.page = page;
            glyph.srcX = i * (size + 2) + 1;
            glyph.srcY = 1;
            glyph.width = size;
            glyph.height = size;
            glyph.xoffset = 1;
            glyph.yoffset = anchor.yoffset;
            glyph.xadvance = size + 2;
            glyph.fixedWidth = true;
            data.setGlyph(icon.glyph(), glyph);
        }
    }

    /** Original monochrome placeholder masks, padded per cell so linear filtering cannot mix neighbors. */
    static Pixmap masks(List<DialogueIcon> icons, int size) {
        var atlas = new Pixmap((size + 2) * icons.size(), size + 2, Pixmap.Format.RGBA8888);
        atlas.setBlending(Pixmap.Blending.None);
        atlas.setColor(Color.CLEAR);
        atlas.fill();
        for (int i = 0; i < icons.size(); i++) {
            int x = i * (size + 2) + 1;
            int y = 1;
            int middle = size / 2;
            int arm = Math.max(2, size / 4);
            int radius = Math.max(2, (size - 2) / 2);
            atlas.setColor(Color.WHITE);
            switch (icons.get(i)) {
                case COIN -> {
                    atlas.fillCircle(x + middle, y + middle, radius);
                    atlas.setColor(Color.CLEAR);
                    atlas.fillRectangle(x + middle - arm / 2, y + middle - arm / 2, arm, arm);
                }
                case MEDICINE -> {
                    atlas.fillRectangle(x + middle - arm / 2, y + 1, arm, size - 2);
                    atlas.fillRectangle(x + 1, y + middle - arm / 2, size - 2, arm);
                }
                case QUEST -> {
                    atlas.fillTriangle(x + middle, y + 1, x + size - 2, y + middle, x + 1, y + middle);
                    atlas.fillTriangle(x + 1, y + middle, x + size - 2, y + middle, x + middle, y + size - 2);
                    atlas.setColor(Color.CLEAR);
                    atlas.fillRectangle(x + middle - 1, y + middle - arm, 2, arm);
                    atlas.fillRectangle(x + middle - 1, y + middle + 1, 2, 2);
                }
            }
        }
        return atlas;
    }
}
