package hu.elte.cssr.model;

import java.io.Serializable;

/** Game simulation speed multipliers. PAUSED halts the clock entirely. */
public enum GameSpeed {
    PAUSED(0.0f, "Paused"),
    NORMAL(1.0f, "1x"),
    FAST(2.0f, "2x"),
    VERY_FAST(4.0f, "4x");

    private final float multiplier;
    private final String displayName;

    GameSpeed(float multiplier, String displayName) {
        this.multiplier = multiplier;
        this.displayName = displayName;
    }

    public float getMultiplier() {
        return multiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isPaused() {
        return this == PAUSED;
    }
}
