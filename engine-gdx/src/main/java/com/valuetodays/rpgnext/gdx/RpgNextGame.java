package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** V01 smoke test: desktop lifecycle, generated tile texture, and frame telemetry. */
public final class RpgNextGame extends ApplicationAdapter {
    private SpriteBatch batch;
    private BitmapFont font;
    private Texture tileTexture;

    @Override
    public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        Pixmap pixmap = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        pixmap.setColor(0.16f, 0.22f, 0.28f, 1f);
        pixmap.fill();
        pixmap.setColor(0.24f, 0.34f, 0.40f, 1f);
        pixmap.fillRectangle(0, 0, 32, 32);
        pixmap.fillRectangle(32, 32, 32, 32);
        tileTexture = new Texture(pixmap);
        tileTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pixmap.dispose();
    }

    @Override
    public void render() {
        Gdx.gl.glClearColor(0.055f, 0.075f, 0.095f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        int tileSize = 64;
        int columns = Gdx.graphics.getWidth() / tileSize + 1;
        int rows = Gdx.graphics.getHeight() / tileSize + 1;
        batch.begin();
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                batch.draw(tileTexture, x * tileSize, y * tileSize, tileSize, tileSize);
            }
        }
        font.draw(batch, "RPG Next - V01 Desktop Runtime", 24, Gdx.graphics.getHeight() - 28);
        font.draw(batch, "FPS: " + Gdx.graphics.getFramesPerSecond(), 24, Gdx.graphics.getHeight() - 54);
        font.draw(batch, String.format("Frame delta: %.3f ms", Gdx.graphics.getDeltaTime() * 1000f),
            24, Gdx.graphics.getHeight() - 78);
        font.draw(batch, "Move or resize this window. Runtime smoke test only.", 24,
            Gdx.graphics.getHeight() - 102);
        batch.end();
    }

    @Override
    public void dispose() {
        if (tileTexture != null) tileTexture.dispose();
        if (font != null) font.dispose();
        if (batch != null) batch.dispose();
    }
}
