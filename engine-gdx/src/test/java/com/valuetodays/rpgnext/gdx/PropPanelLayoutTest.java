package com.valuetodays.rpgnext.gdx;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PropPanelLayoutTest {
    @Test void oneLineCompensationShrinksBothAxesWithoutTouchingContinueBar() {
        float width = PropPanelLayout.textWidth(18 * 23, 0);
        var panel = PropPanelLayout.measure(width, 28, 28);
        assertTrue(panel.width() < 480);
        assertTrue(panel.height() < 200);
        assertEquals(480, panel.left() + panel.width() / 2);
        assertEquals(480, panel.iconLeft() + panel.icon() / 2);
        assertEquals(16, panel.bodyTop() - 28 - panel.bottom());
        assertTrue(panel.bottom() > 129);
        assertTrue(PropPanelLayout.textWidth(40, 0) < width);
    }

    @Test void maximumStoryLengthsWrapAndGrowBeforeChangingFont() {
        for (int pass = 0; pass <= 2; pass++) {
            float width = PropPanelLayout.textWidth(180 * 23, pass);
            int columns = (int) (width / 23);
            float title = Math.ceilDiv(48, columns) * 28;
            float body = Math.ceilDiv(180, columns) * 28;
            var panel = PropPanelLayout.measure(width, title, body);
            assertTrue(panel.width() <= 880);
            assertTrue(panel.iconBottom() > panel.titleTop());
            assertTrue(panel.titleTop() - title > panel.bodyTop());
            assertEquals(panel.bottom() + 16, panel.bodyTop() - body);
            if (pass == 0) {
                assertTrue(panel.height() > 360);
            } else {
                assertTrue(panel.height() <= 360);
                assertTrue(panel.bottom() > 129);
                assertTrue(panel.bottom() + panel.height() < 540);
            }
        }
    }
}
