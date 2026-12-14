package com.valuetodays.rpgnext.core;

/** Duration in seconds per cardinal tile step. */
public record MovementConfig(double secondsPerTile) {
    public static final MovementConfig NORMAL = new MovementConfig(0.2);
    public static final MovementConfig SLOW = new MovementConfig(2.0);

    public MovementConfig {
        if (!Double.isFinite(secondsPerTile) || secondsPerTile <= 0) {
            throw new IllegalArgumentException("Movement duration must be positive and finite");
        }
    }
}
