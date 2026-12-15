package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.RIGHT;
import static org.junit.jupiter.api.Assertions.*;

class GameSessionTest {
    @Test void menuPauseResumeAndNewGameUseFreshSessionState() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var game = new GameSession(ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            assertEquals(GameSession.Mode.TITLE, game.mode());
            assertNull(game.runtime());
            game.update(5, RuntimeCoordinator.Input.NONE);
            game.newGame();
            var r = game.runtime();
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            game.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
            game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
            assertNotNull(r.dialogue());
            var first = r.dialogue();
            game.pause();
            game.update(60, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertEquals(first, r.dialogue());
            game.resume();
            game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertNotEquals(first, r.dialogue());
            game.newGame();
            assertNotSame(r, game.runtime());
            assertNull(game.runtime().dialogue());
            assertTrue(game.runtime().progress().flags().isEmpty());
        }
    }
}
