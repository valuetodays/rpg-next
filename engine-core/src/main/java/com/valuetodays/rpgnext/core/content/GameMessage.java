package com.valuetodays.rpgnext.core.content;

import java.util.Objects;

/** A transient typed system message, separate from a committed resource receipt. */
public record GameMessage(Level level, String text) {
    public enum Level { INFO, SUCCESS, WARN, ERROR }

    public GameMessage {
        Objects.requireNonNull(level);
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Message text is required");
        }
    }

    public static GameMessage info(String text) { return new GameMessage(Level.INFO, text); }
    public static GameMessage success(String text) { return new GameMessage(Level.SUCCESS, text); }
    public static GameMessage warn(String text) { return new GameMessage(Level.WARN, text); }
    public static GameMessage error(String text) { return new GameMessage(Level.ERROR, text); }
}
