package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import java.nio.file.Path;

/** Generate glyphs at the actual output resolution, then express metrics in UI units. */
final class HudFont {
    private HudFont() {}

    static BitmapFont create(float scale) {
        String windows = System.getenv("WINDIR");
        if (windows != null && !windows.isBlank()) {
            for (String name : new String[]{"segoeui.ttf", "arial.ttf"}) {
                var source = Gdx.files.absolute(Path.of(windows, "Fonts", name).toString());
                if (!source.exists()) {
                    continue;
                }
                FreeTypeFontGenerator generator = null;
                try {
                    generator = new FreeTypeFontGenerator(source);
                    var p = new FreeTypeFontGenerator.FreeTypeFontParameter();
                    p.size = Math.round(15 * scale);
                    p.minFilter = TextureFilter.Linear;
                    p.magFilter = TextureFilter.Linear;
                    var font = generator.generateFont(p);
                    font.getData().setScale(1f / scale);
                    return font;
                } catch (RuntimeException e) {
                    Gdx.app.log("HUD", "Cannot load local font " + name + ": " + e.getMessage());
                } finally {
                    if (generator != null) {
                        generator.dispose();
                    }
                }
            }
        }
        // No Windows font is copied into the repository or distributed.
        // Bitmap fallback remains readable at scale, but cannot guarantee sharp glyphs.
        Gdx.app.log("HUD", "Using default bitmap font fallback");
        var font = new BitmapFont();
        font.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        return font;
    }
}
