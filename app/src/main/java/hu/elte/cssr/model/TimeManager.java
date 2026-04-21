package hu.elte.cssr.model;

import java.io.Serializable;

/**
 * Tick-based simulation clock. Accumulates scaled real-time seconds and converts
 * them to discrete ticks (10 ticks/sec at 1×). Supports PAUSED/NORMAL/FAST/VERY_FAST speeds.
 */
public class TimeManager implements java.io.Serializable {
    public static final float TICK_DURATION_SECONDS = 0.1f; // 10 ticks/sec at 1×

    private GameSpeed speed;
    private float accumulatedScaledSeconds;
    private long elapsedTicks;

    public TimeManager() {
        this.speed = GameSpeed.NORMAL;
        this.accumulatedScaledSeconds = 0.0f;
        this.elapsedTicks = 0L;
    }

    public void setSpeed(GameSpeed speed) {
        if (speed != null) {
            this.speed = speed;
        }
    }

    public GameSpeed getSpeed() {
        return speed;
    }

    public void pause() {
        setSpeed(GameSpeed.PAUSED);
    }

    public void resume() {
        if (speed == GameSpeed.PAUSED) {
            setSpeed(GameSpeed.NORMAL);
        }
    }

    public boolean isPaused() {
        return speed.isPaused();
    }

    public void update(float realDeltaSeconds) {
        if (realDeltaSeconds <= 0.0f || isPaused()) return;
        accumulatedScaledSeconds += realDeltaSeconds * speed.getMultiplier();
    }

    public int consumeReadyTicks() {
        int readyTicks = (int) (accumulatedScaledSeconds / TICK_DURATION_SECONDS);

        if (readyTicks > 0) {
            accumulatedScaledSeconds -= readyTicks * TICK_DURATION_SECONDS;
            elapsedTicks += readyTicks;
        }

        return readyTicks;
    }

    public long getElapsedTicks() {
        return elapsedTicks;
    }

    public long getElapsedSeconds() {
        return (long) (elapsedTicks * TICK_DURATION_SECONDS);
    }

    public String getFormattedElapsedTime() {
        long totalSeconds = getElapsedSeconds();
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    public String getSpeedText() {
        return "Speed: " + speed.getDisplayName();
    }

    public String getTimeText() {
        return "Time: " + getFormattedElapsedTime();
    }

    public void reset() {
        speed = GameSpeed.NORMAL;
        accumulatedScaledSeconds = 0.0f;
        elapsedTicks = 0L;
    }
}
