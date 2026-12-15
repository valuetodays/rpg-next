package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.Objects;

/** Pure Java game entry and pause lifecycle; the content and runtime own gameplay. */
public final class GameSession {
    public enum Mode { TITLE, EXPLORING, PAUSED }

    private final ContentPack content;
    private Mode mode = Mode.TITLE;
    private RuntimeCoordinator runtime;

    public GameSession(ContentPack content) {
        this.content = Objects.requireNonNull(content);
    }

    public ContentPack content() { return content; }
    public Mode mode() { return mode; }
    public RuntimeCoordinator runtime() { return runtime; }

    public String objective() {
        if (runtime == null) {
            throw new IllegalStateException("No active game");
        }
        return content.objective(runtime.map().id(), runtime.progress().flags());
    }

    public void newGame() {
        runtime = new RuntimeCoordinator(content.catalog(), content.initialMap());
        mode = Mode.EXPLORING;
    }

    public void pause() {
        if (mode == Mode.EXPLORING) {
            mode = Mode.PAUSED;
        }
    }

    public void resume() {
        if (mode == Mode.PAUSED) {
            mode = Mode.EXPLORING;
        }
    }

    public void update(double elapsed, RuntimeCoordinator.Input input) {
        if (mode == Mode.EXPLORING) {
            runtime.advanceFrame(elapsed, input);
        }
    }
}
