package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** A disposable presentation session. Never resolves user.home, installed content or existing saves. */
final class IsolatedStoryRun implements AutoCloseable {
    private final StoryContentBundle content;
    private final Path saveDirectory;
    private GameSession session;
    private boolean closed;

    IsolatedStoryRun(StoryContentBundle content) throws IOException {
        this.content = Objects.requireNonNull(content);
        session = freshSession();
        saveDirectory = Files.createTempDirectory("rpg-next-debug-room-");
    }

    StoryContentBundle content() { return content; }
    Path saveDirectory() { return saveDirectory; }
    GameSession session() { return session; }

    private GameSession freshSession() {
        var fresh = GameSession.forChapter(content.base(), content.chapter());
        fresh.newGame();
        return fresh;
    }

    GameSession reset() throws IOException {
        if (closed || session.mode() != GameSession.Mode.EXPLORING || !session.canSave()) {
            throw new IllegalStateException("Reset requires a live, stable exploration session");
        }
        var fresh = freshSession();
        clearSlots();
        session = fresh;
        return session;
    }

    private void clearSlots() throws IOException {
        Files.deleteIfExists(saveDirectory.resolve("manual.sav"));
        Files.deleteIfExists(saveDirectory.resolve("auto.sav"));
    }

    @Override public void close() throws IOException {
        if (!closed) {
            clearSlots();
            Files.delete(saveDirectory);
            closed = true;
        }
    }
}
