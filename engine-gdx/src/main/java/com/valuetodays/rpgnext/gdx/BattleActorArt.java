package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.HashMap;
import java.util.Map;

/** GPU owner for validated, optional battle-only actor images. */
final class BattleActorArt implements AutoCloseable {
    private final BattleActorAssets assets;
    private final Map<String, Texture> textures = new HashMap<>();

    BattleActorArt(BattleActorAssets assets) {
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

    boolean draw(SpriteBatch batch, String actor, BattleActorAssets.State state,
                 float footX, float footY, boolean facingLeft, float scale) {
        var draw = assets.draw(actor, state, footX, footY, facingLeft);
        if (draw == null) {
            return false;
        }
        draw = BattleStageLayout.stage(draw, footX, footY, scale);
        var frame = draw.frame();
        batch.draw(textures.get(draw.image()), draw.x(), draw.y(), draw.width(), draw.height(),
            frame.x(), frame.y(), frame.width(), frame.height(), draw.flipX(), false);
        return true;
    }

    @Override public void close() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
