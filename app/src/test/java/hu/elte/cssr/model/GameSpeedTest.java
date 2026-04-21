package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameSpeedTest {

    @Test
    void pausedMultiplierIsZero() {
        assertEquals(0f, GameSpeed.PAUSED.getMultiplier(), 0.001f);
    }

    @Test
    void normalMultiplierIsOne() {
        assertEquals(1f, GameSpeed.NORMAL.getMultiplier(), 0.001f);
    }

    @Test
    void fastMultiplierIsGreaterThanNormal() {
        assertTrue(GameSpeed.FAST.getMultiplier() > GameSpeed.NORMAL.getMultiplier());
    }

    @Test
    void veryFastMultiplierIsGreaterThanFast() {
        assertTrue(GameSpeed.VERY_FAST.getMultiplier() > GameSpeed.FAST.getMultiplier());
    }

    @Test
    void pausedIsPaused() {
        assertTrue(GameSpeed.PAUSED.isPaused());
    }

    @Test
    void normalIsNotPaused() {
        assertFalse(GameSpeed.NORMAL.isPaused());
    }

    @Test
    void allSpeedsHaveDisplayName() {
        for (GameSpeed s : GameSpeed.values()) {
            assertNotNull(s.getDisplayName());
            assertFalse(s.getDisplayName().isBlank());
        }
    }
}
