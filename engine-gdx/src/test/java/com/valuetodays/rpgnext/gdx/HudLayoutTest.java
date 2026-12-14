package com.valuetodays.rpgnext.gdx;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HudLayoutTest {
    @Test void logicalGeometryScalesWithoutChangingWithResolutionAlone() {
        for (double scale : new double[]{1, 1.25, 1.5, 1.75, 2}) {
            var layout = HudLayout.of((int)(1440 * scale), (int)(900 * scale), scale, true);
            assertEquals(2, layout.columns());
            assertEquals(12, layout.visibleRows());
            assertEquals(Math.round(264 * scale), layout.panelPixels());
            assertEquals(scale, layout.scale(), 1e-6);
            assertEquals(layout.panelPixels(), layout.reservePixels(true));
            assertEquals(0, layout.reservePixels(false));
            assertTrue(layout.overHud(layout.panelPixels()-1));
            assertFalse(layout.overHud(layout.panelPixels()));
        }
        assertEquals(HudLayout.of(1440,900,1,true).panelPixels(),
            HudLayout.of(3840,2160,1,true).panelPixels());
    }

    @Test void observedMaximizedWindowAndSmallWindow() {
        var max = HudLayout.of(2880,1659,2,true);
        assertEquals(2, max.columns());
        assertEquals(528, max.panelPixels());
        assertEquals(0, max.maxOffset());
        var small = HudLayout.of(1280,720,2,true);
        assertEquals(1, small.columns());
        assertTrue(small.panelPixels() <= 432);
        assertTrue(small.visibleRows() < 21);
        int offset = 0;
        while (offset < small.maxOffset()) {
            offset = small.page(offset, 1);
        }
        assertEquals(21, offset + small.visibleRows());
        assertEquals(0, small.page(0, -1));
        assertEquals(0, HudLayout.of(1280,720,2,false).panelPixels());
    }

    @Test void extremeSizeAndInvalidScale() {
        assertEquals(1, HudLayout.normalizeScale(Double.NaN), 0);
        assertEquals(1, HudLayout.normalizeScale(-1), 0);
        var tiny = HudLayout.of(20,1,2,true);
        assertEquals(0, tiny.panelPixels());
        assertFalse(tiny.overHud(0));
        assertEquals(0, tiny.reservePixels(true));
    }
}
