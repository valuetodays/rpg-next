package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.HashMap;
import java.util.Map;

/** GPU owner for the exact validated atlas bytes loaded from the chosen content source. */
final class TiledAtlasArt implements AutoCloseable {
    private final Map<TiledAtlasAssets.Atlas, Texture> textures = new HashMap<>();
    private final Map<String, TextureRegion[]> regions = new HashMap<>();

    TiledAtlasArt(TiledAtlasAssets assets) {
        try {
            for (var entry : assets.maps().entrySet()) {
                var atlas = entry.getValue();
                var texture = textures.get(atlas);
                if (texture == null) {
                    byte[] bytes = atlas.png();
                    var pixmap = new Pixmap(bytes, 0, bytes.length);
                    try {
                        texture = new Texture(pixmap);
                        textures.put(atlas, texture);
                        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                    } finally {
                        pixmap.dispose();
                    }
                }
                var tiles = new TextureRegion[atlas.count()];
                for (int i = 0; i < tiles.length; i++) {
                    var rect = atlas.rectangle(i);
                    tiles[i] = new TextureRegion(texture, rect.x(), rect.y(), rect.width(), rect.height());
                }
                regions.put(entry.getKey(), tiles);
            }
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    void drawTile(SpriteBatch batch, TiledBlockoutMap map, int gid, float x, float y, float size) {
        var tiles = regions.get(map.id());
        batch.draw(tiles[gid - map.firstGid()], x, y, size, size);
    }

    @Override public void close() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
        regions.clear();
    }
}
