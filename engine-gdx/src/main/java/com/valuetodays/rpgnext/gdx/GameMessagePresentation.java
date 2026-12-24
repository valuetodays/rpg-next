package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.valuetodays.rpgnext.core.content.GameMessage;

/** Shared toast presentation: severity is visual, never prepended to the message body. */
final class GameMessagePresentation {
    private static final Color INFO = Color.valueOf("9ac9ee");
    private static final Color SUCCESS = Color.valueOf("a2d6a0");
    private static final Color WARN = Color.valueOf("ffd283");
    private static final Color ERROR = Color.valueOf("f0a4a4");

    private GameMessagePresentation() {}

    static Color accent(GameMessage.Level level) {
        return switch (level) {
            case INFO -> INFO;
            case SUCCESS -> SUCCESS;
            case WARN -> WARN;
            case ERROR -> ERROR;
        };
    }

    static String body(GameMessage message) {
        return message.text();
    }
}
