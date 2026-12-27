package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.valuetodays.rpgnext.core.content.GameSave;

/** One application, one window. The product launcher never loads this host. */
final class PlaytestWindow extends ApplicationAdapter {
    private final StoryGame game;
    private final GameSave start;
    private PlaytestOverlay overlay;

    PlaytestWindow(StoryGame game, GameSave start) {
        this.game = game;
        this.start = start;
    }

    @Override public void create() {
        game.create();
        if (start != null) {
            PlaytestEntry.resume(game.liveSession(), start);
        }
        overlay = new PlaytestOverlay();
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }
    @Override public void render() {
        game.render();
        overlay.draw(game);
    }
    @Override public void pause() { game.pause(); }
    @Override public void resume() { game.resume(); }
    @Override public void dispose() {
        if (overlay != null) {
            overlay.dispose();
        }
        game.dispose();
    }
}
