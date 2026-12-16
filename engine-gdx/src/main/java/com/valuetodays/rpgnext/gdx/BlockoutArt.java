package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.Color;

/** Original flat-color palette for readable Tiled blockout previews. */
final class BlockoutArt implements AutoCloseable {
    private static final int TILE_SIZE = 32;
    private static final int[] COLORS = {
        0x4a5e3fff, 0x846f4dff, 0x325b70ff, 0x6f4d31ff,
        0x694e39ff, 0x676963ff, 0x443e37ff, 0x53322cff,
        0x755335ff, 0x846952ff, 0x4f4133ff, 0x68482dff,
        0x533923ff, 0x304e34ff, 0x675741ff, 0xb0925bff
    };

    private final Texture[] tiles = new Texture[COLORS.length];
    private final Texture pixel;

    BlockoutArt() {
        for (int i = 0; i < COLORS.length; i++) {
            var pixmap = new Pixmap(TILE_SIZE, TILE_SIZE, Pixmap.Format.RGBA8888);
            pixmap.setColor(color(COLORS[i]));
            pixmap.fill();
            pixmap.setColor(0x232725ff);
            pixmap.drawRectangle(0, 0, TILE_SIZE, TILE_SIZE);
            addPattern(pixmap, i);
            tiles[i] = new Texture(pixmap);
            tiles[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            pixmap.dispose();
        }
        var one = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        one.setColor(Color.WHITE);
        one.fill();
        pixel = new Texture(one);
        pixel.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        one.dispose();
    }

    private static Color color(int rgba) {
        float red = ((rgba >>> 24) & 0xff) / 255f;
        float green = ((rgba >>> 16) & 0xff) / 255f;
        float blue = ((rgba >>> 8) & 0xff) / 255f;
        float alpha = (rgba & 0xff) / 255f;
        return new Color(red, green, blue, alpha);
    }

    private static void addPattern(Pixmap pixmap, int index) {
        pixmap.setColor(0x9b9b82ff);
        switch (index) {
            case 0 -> {
                for (int i = 0; i < 8; i++) {
                    pixmap.drawPixel(4 + (i * 7) % 24, 5 + (i * 11) % 22);
                }
            }
            case 1 -> {
                for (int y = 6; y < 30; y += 8) {
                    pixmap.drawLine(3, y, 28, y - 1);
                }
            }
            case 2 -> {
                pixmap.drawLine(3, 9, 27, 9);
                pixmap.drawLine(6, 19, 25, 19);
            }
            case 3, 4 -> {
                for (int y = 8; y < 32; y += 8) {
                    pixmap.drawLine(1, y, 30, y);
                }
            }
            case 5, 6, 7 -> {
                pixmap.drawLine(0, 16, 31, 16);
                pixmap.drawLine(16, 0, 16, 15);
            }
            case 8, 9, 10, 11 -> {
                pixmap.drawRectangle(5, 5, 22, 22);
                pixmap.drawLine(8, 16, 24, 16);
            }
            case 12, 13 -> {
                pixmap.drawCircle(16, 16, 11);
                pixmap.drawCircle(16, 16, 6);
            }
            case 14, 15 -> {
                pixmap.drawLine(4, 10, 27, 10);
                pixmap.drawLine(7, 22, 24, 22);
            }
            default -> {
            }
        }
    }

    void drawTile(SpriteBatch batch, int gid, int firstGid, float x, float y, float width, float height) {
        int index = gid - firstGid;
        if (index < 0 || index >= tiles.length) {
            throw new IllegalArgumentException("Unsupported blockout tile GID: " + gid);
        }
        batch.draw(tiles[index], x, y, width, height);
    }

    void drawOverlay(SpriteBatch batch, float x, float y, float width, float height, Color tint) {
        batch.setColor(tint);
        batch.draw(pixel, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void close() {
        for (var tile : tiles) {
            if (tile != null) {
                tile.dispose();
            }
        }
        pixel.dispose();
    }
}
