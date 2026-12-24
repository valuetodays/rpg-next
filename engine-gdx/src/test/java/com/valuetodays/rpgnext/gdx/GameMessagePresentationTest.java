package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.valuetodays.rpgnext.core.content.GameMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameMessagePresentationTest {
    @Test void severityNeverAddsOrStripsWordsFromTheMessageBody() {
        for (var level : GameMessage.Level.values()) {
            assertEquals("交易失败：银两、物品不足或超限",
                GameMessagePresentation.body(new GameMessage(level, "交易失败：银两、物品不足或超限")));
            assertEquals("警告来自正文",
                GameMessagePresentation.body(new GameMessage(level, "警告来自正文")));
        }
    }

    @Test void everySeverityKeepsItsDistinctAccentForTextAndBorder() {
        assertEquals(Color.valueOf("9ac9ee"), GameMessagePresentation.accent(GameMessage.Level.INFO));
        assertEquals(Color.valueOf("a2d6a0"), GameMessagePresentation.accent(GameMessage.Level.SUCCESS));
        assertEquals(Color.valueOf("ffd283"), GameMessagePresentation.accent(GameMessage.Level.WARN));
        assertEquals(Color.valueOf("f0a4a4"), GameMessagePresentation.accent(GameMessage.Level.ERROR));
    }
}
