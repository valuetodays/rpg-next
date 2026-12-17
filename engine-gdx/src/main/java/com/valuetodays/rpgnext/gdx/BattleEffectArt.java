package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.HashMap;
import java.util.Map;

/** Owns only the validated source-local effect textures. */
final class BattleEffectArt implements AutoCloseable {
    private final BattleEffectAssets assets;
    private final Map<String, Texture> textures = new HashMap<>();

    BattleEffectArt(BattleEffectAssets assets) {
        this.assets = assets;
        try {
            for (var image : assets.images().values()) {
                byte[] bytes = image.png();
                var pixmap = new Pixmap(bytes, 0, bytes.length);
                try {
                    var texture = new Texture(pixmap);
                    textures.put(image.path(), texture);
                    texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                } finally {
                    pixmap.dispose();
                }
            }
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    void draw(SpriteBatch batch, BattlePlayback playback, Map<String, BattleEffectAssets.Point> anchors) {
        if (playback.finished()) {
            return;
        }
        for (var draw : assets.draws(playback.active(), playback.profile(), playback.phase(),
            playback.phaseProgress(), anchors)) {
            var rect = draw.rect();
            batch.draw(textures.get(draw.image()), draw.center().x() - draw.width() / 2f,
                draw.center().y() - draw.height() / 2f, draw.width(), draw.height(),
                rect.x(), rect.y(), rect.width(), rect.height(), draw.flipX(), false);
        }
    }

    @Override public void close() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
