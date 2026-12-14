package com.valuetodays.rpgnext.core;

/** Pure coordinate and camera math; origin is bottom left. */
public final class WorldGeometry {
    private WorldGeometry() {}
    public static int tile(float world, int size) { return (int)Math.floor(world / size); }
    public static float center(int tile, int size) { return (tile + 0.5f) * size; }
    public static float camera(float target, float extent, float visible) {
        if (visible >= extent) {
            return extent / 2f;
        }
        return Math.clamp(target, visible / 2f, extent - visible / 2f);
    }
}
