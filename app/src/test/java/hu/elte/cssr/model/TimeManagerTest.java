package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimeManagerTest {

    private TimeManager tm;

    @BeforeEach
    void setUp() {
        tm = new TimeManager();
    }

    @Test
    void defaultSpeedIsNormal() {
        assertEquals(GameSpeed.NORMAL, tm.getSpeed());
    }

    @Test
    void pauseStopsTickAccumulation() {
        tm.pause();
        assertTrue(tm.isPaused());
        tm.update(10f);
        assertEquals(0, tm.consumeReadyTicks());
    }

    @Test
    void resumeAfterPauseUnpausesCorrectly() {
        tm.pause();
        tm.resume();
        assertFalse(tm.isPaused());
    }

    @Test
    void updateAccumulatesTicksAtNormalSpeed() {
        tm.update(1.0f);
        int ticks = tm.consumeReadyTicks();
        assertTrue(ticks > 0);
    }

    @Test
    void fastSpeedProducesMoreTicks() {
        TimeManager fast = new TimeManager();
        fast.setSpeed(GameSpeed.FAST);
        fast.update(1.0f);
        int fastTicks = fast.consumeReadyTicks();

        TimeManager normal = new TimeManager();
        normal.update(1.0f);
        int normalTicks = normal.consumeReadyTicks();

        assertTrue(fastTicks > normalTicks);
    }

    @Test
    void consumeReadyTicksIsIdempotentWhenNoUpdate() {
        tm.update(0.05f);
        tm.consumeReadyTicks();
        assertEquals(0, tm.consumeReadyTicks());
    }

    @Test
    void formattedTimeStartsAtZero() {
        assertEquals("00:00", tm.getFormattedElapsedTime());
    }

    @Test
    void elapsedSecondsIncreasesWithTicks() {
        tm.update(10f);
        tm.consumeReadyTicks();
        assertTrue(tm.getElapsedSeconds() > 0);
    }

    @Test
    void resetClearsState() {
        tm.update(5f);
        tm.consumeReadyTicks();
        tm.reset();
        assertEquals(0, tm.getElapsedTicks());
        assertEquals(GameSpeed.NORMAL, tm.getSpeed());
    }

    @Test
    void speedTextContainsSpeedLabel() {
        assertNotNull(tm.getSpeedText());
        assertFalse(tm.getSpeedText().isBlank());
    }

    @Test
    void timeTextContainsFormattedTime() {
        assertNotNull(tm.getTimeText());
        assertTrue(tm.getTimeText().contains(":"));
    }

    @Test
    void setNullSpeedDoesNotCrash() {
        tm.setSpeed(null);
        assertEquals(GameSpeed.NORMAL, tm.getSpeed());
    }


    @Test
    void zeroDeltaProducesNoTicks() {
        TimeManager tm = new TimeManager();
        tm.update(0f);
        assertEquals(0, tm.consumeReadyTicks());
    }

    @Test
    void negativeDeltaProducesNoTicks() {
        TimeManager tm = new TimeManager();
        tm.update(-5f);
        assertEquals(0, tm.consumeReadyTicks());
    }

    @Test
    void veryFastSpeedAccumulatesMoreTicks() {
        TimeManager tm = new TimeManager();
        tm.setSpeed(GameSpeed.VERY_FAST);
        tm.update(1.0f);
        int vf = tm.consumeReadyTicks();

        TimeManager tn = new TimeManager();
        tn.update(1.0f);
        int normal = tn.consumeReadyTicks();

        assertTrue(vf > normal * 2);
    }

    @Test
    void resumeFromPauseDoesNotCatchUpTicks() {
        TimeManager tm = new TimeManager();
        tm.pause();
        tm.update(100f); // 100 seconds while paused
        tm.resume();
        tm.update(0.1f); // one normal tick worth
        int ticks = tm.consumeReadyTicks();
        assertTrue(ticks < 5, "Should not accumulate ticks while paused");
    }
}
