package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.SceneEnvironment;
import java.util.ArrayList;
import java.util.List;

/** Deterministic cosmetic rain in normalized viewport coordinates, with no GL dependency. */
final class WeatherOverlay {
    record Drop(float x, float y, float length) {}

    private WeatherOverlay() {}

    static float nightAlpha(SceneEnvironment.State state) {
        if (state.light() != SceneEnvironment.Light.NIGHT) {
            return 0;
        }
        return state.outdoors() ? .34f : .18f;
    }

    static List<Drop> drops(SceneEnvironment.State state, double elapsed) {
        if (!Double.isFinite(elapsed) || elapsed < 0) {
            throw new IllegalArgumentException("Invalid weather time");
        }
        int count = switch (state.visibleWeather()) {
            case CLEAR -> 0;
            case LIGHT_RAIN -> 22;
            case RAIN -> 64;
        };
        var result = new ArrayList<Drop>(count);
        double phase = elapsed % 10;
        for (int i = 0; i < count; i++) {
            float x = .01f + .98f * ((i * 73 + 19) % 257) / 257f;
            double travel = ((i * 113 + 7) % 251) / 251.0 - phase * (0.8 + (i % 3) * .1);
            float y = (float) (travel - Math.floor(travel));
            float length = Math.min(1 - y, .025f + (i % 4) * .006f);
            result.add(new Drop(x, y, length));
        }
        return List.copyOf(result);
    }
}
