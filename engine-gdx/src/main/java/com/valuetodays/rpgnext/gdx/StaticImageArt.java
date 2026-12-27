package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.HashMap;
import java.util.Map;

/** Shared GPU owner for all static image regions in one content source. */
final class StaticImageArt implements AutoCloseable {
    private final StaticImageAssets assets;
    private final Map<String, Texture> textures = new HashMap<>();

    StaticImageArt(StaticImageAssets assets) {
        this.assets = assets;
        try {
            for (var image : assets.images().values()) {
                byte[] bytes = image.png();
                var pixmap = new Pixmap(bytes, 0, bytes.length);
                try {
                    var texture = new Texture(pixmap);
                    textures.put(image.path(), texture);
                    var filter = image.sampling() == StaticImageAssets.Sampling.LINEAR
                        ? Texture.TextureFilter.Linear : Texture.TextureFilter.Nearest;
                    texture.setFilter(filter, filter);
                } finally {
                    pixmap.dispose();
                }
            }
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    void anchored(SpriteBatch batch, String id, float x, float y) {
        draw(batch, assets.anchored(id, x, y));
    }

    void contain(SpriteBatch batch, String id, float x, float y, float width, float height) {
        draw(batch, assets.contain(id, x, y, width, height));
    }

    void speaker(SpriteBatch batch, CharacterArtPlan.SpeakerArt art, float bottom) {
        if (!art.bust()) {
            contain(batch, art.image(), 54, bottom, 174, 174);
            return;
        }
        var image = assets.require(art.image());
        var region = image.region();
        int height = Math.max(1, Math.round(region.height() * .56f));
        float scale = Math.min(286f / region.width(), 230f / height);
        float width = region.width() * scale;
        batch.draw(textures.get(image.path()), 24 + (286 - width) / 2, bottom, width, height * scale,
            region.x(), region.y(), region.width(), height, false, false);
    }

    private void draw(SpriteBatch batch, StaticImageAssets.Draw draw) {
        var region = draw.region();
        batch.draw(textures.get(draw.path()), draw.x(), draw.y(), draw.width(), draw.height(),
            region.x(), region.y(), region.width(), region.height(), false, false);
    }

    @Override public void close() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
