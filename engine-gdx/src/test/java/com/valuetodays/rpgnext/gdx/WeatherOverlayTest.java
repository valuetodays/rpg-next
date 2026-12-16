package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.SceneEnvironment.State;
import com.valuetodays.rpgnext.core.content.SceneEnvironment.Light;
import com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WeatherOverlayTest {
    @Test void rainIsCosmeticBoundedAndSuppressedIndoors() {
        var heavy = new State(Weather.RAIN, Light.DAY, true);
        var light = new State(Weather.LIGHT_RAIN, Light.DAY, true);
        var indoor = new State(Weather.RAIN, Light.NIGHT, false);
        assertTrue(WeatherOverlay.drops(indoor, 2).isEmpty());
        assertEquals(64, WeatherOverlay.drops(heavy, 2).size());
        assertEquals(22, WeatherOverlay.drops(light, 2).size());
        assertEquals(WeatherOverlay.drops(heavy, 2), WeatherOverlay.drops(heavy, 2));
        assertNotEquals(WeatherOverlay.drops(heavy, 2), WeatherOverlay.drops(heavy, 2.1));
        for (var d : WeatherOverlay.drops(heavy, 2)) {
            assertTrue(d.x() >= 0 && d.x() <= 1);
            assertTrue(d.y() >= 0 && d.y() <= 1);
            assertTrue(d.length() >= 0 && d.y() + d.length() <= 1.000001f);
        }
        assertEquals(0f, WeatherOverlay.nightAlpha(heavy));
        assertTrue(WeatherOverlay.nightAlpha(indoor) > 0);
        assertTrue(WeatherOverlay.nightAlpha(indoor) < WeatherOverlay.nightAlpha(new State(Weather.RAIN, Light.NIGHT, true)));
    }
}
