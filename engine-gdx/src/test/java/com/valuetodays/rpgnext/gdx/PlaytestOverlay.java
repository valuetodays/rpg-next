package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;

/** Draw after the game in its restored 960 x 540 HUD viewport. No input processor. */
final class PlaytestOverlay {
    private static final Color[] COLORS = {
        Color.valueOf("ef535078"), Color.valueOf("ffb632aa"), Color.valueOf("48dd88aa"),
        Color.valueOf("35caffbf"), Color.valueOf("ff75e5ff"), Color.WHITE
    };
    private final GridInspector grid = new GridInspector();
    private boolean showGrid;
    private final EventInspector events = new EventInspector();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final Texture white;

    PlaytestOverlay() {
        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0, 0, 960, 540));
        var pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            pixel.setColor(Color.WHITE);
            pixel.fill();
            white = new Texture(pixel);
        } finally {
            pixel.dispose();
        }
    }

    void draw(StoryGame host) {
        if (Gdx.input.isKeyJustPressed(Keys.V)) {
            events.toggle();
        }
        if (Gdx.input.isKeyJustPressed(Keys.N)) {
            events.turn(1);
        }
        if (Gdx.input.isKeyJustPressed(Keys.B)) {
            events.turn(-1);
        }
        if (Gdx.input.isKeyJustPressed(Keys.G)) {
            showGrid = !showGrid;
        }
        var session = host.liveSession();
        boolean map = showGrid && session != null
            && session.mode() == com.valuetodays.rpgnext.core.content.GameSession.Mode.EXPLORING;
        var lines = events.lines(session);
        if (!map && lines.isEmpty()) {
            return;
        }
        batch.begin();
        if (map) {
            var runtime = session.runtime();
            grid.select(runtime.map());
            grid.draw(host.worldCenterX(), host.worldCenterY(), runtime.movement().positions(),
                (kind, x, y, w, h) -> {
                    batch.setColor(COLORS[kind.ordinal()]);
                    batch.draw(white, x, y, w, h);
                });
            batch.setColor(.035f, .08f, .12f, .94f);
            batch.draw(white, 135, 478, 690, 23);
            batch.setColor(Color.WHITE);
            font.draw(batch, "G  GRID", 145, 496);
            int x = 235;
            for (var kind : GridInspector.Kind.values()) {
                var color = COLORS[kind.ordinal()];
                batch.setColor(color.r, color.g, color.b, 1);
                batch.draw(white, x, 484, 10, 10);
                batch.setColor(Color.WHITE);
                font.draw(batch, kind.name(), x + 15, 496);
                x += 98;
            }
        }
        if (!lines.isEmpty()) {
            batch.setColor(.035f, .08f, .12f, .92f);
            batch.draw(white, 8, 472 - 18 * lines.size() - 16, 358, 18 * lines.size() + 16);
            batch.setColor(Color.WHITE);
            int y = 462;
            for (int i = 0; i < lines.size(); i++) {
                var line = lines.get(i);
                layout.setText(font, line, 0, line.length(), i == 0 || i == 6 ? Color.GOLD : Color.WHITE,
                    338, Align.left, false, "...");
                font.draw(batch, layout, 18, y);
                y -= 18;
            }
        }
        batch.end();
    }

    void dispose() {
        white.dispose();
        font.dispose();
        batch.dispose();
    }
}
