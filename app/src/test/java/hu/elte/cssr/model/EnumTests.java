package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MapSizeTest {

    @Test
    void smallHasPositiveDimensions() {
        assertTrue(MapSize.SMALL.width > 0);
        assertTrue(MapSize.SMALL.height > 0);
    }

    @Test
    void mediumIsLargerThanSmall() {
        assertTrue(MapSize.MEDIUM.width >= MapSize.SMALL.width);
        assertTrue(MapSize.MEDIUM.height >= MapSize.SMALL.height);
    }

    @Test
    void largeIsLargerThanMedium() {
        assertTrue(MapSize.LARGE.width >= MapSize.MEDIUM.width);
        assertTrue(MapSize.LARGE.height >= MapSize.MEDIUM.height);
    }
}

class BridgeTypeTest {

    @Test
    void woodenIsCheapestAndShortest() {
        assertTrue(BridgeType.WOODEN.cost <= BridgeType.STONE.cost);
        assertTrue(BridgeType.WOODEN.maxSpan <= BridgeType.STONE.maxSpan);
    }

    @Test
    void steelIsMostExpensive() {
        assertTrue(BridgeType.STEEL.cost >= BridgeType.STONE.cost);
    }

    @Test
    void allBridgesHavePositiveCost() {
        for (BridgeType bt : BridgeType.values()) {
            assertTrue(bt.cost > 0);
            assertTrue(bt.maxSpan > 0);
            assertTrue(bt.speedLimit > 0);
        }
    }

    @Test
    void allBridgesHaveDisplayName() {
        for (BridgeType bt : BridgeType.values()) {
            assertNotNull(bt.displayName);
            assertFalse(bt.displayName.isBlank());
        }
    }
}

class DirectionTest {

    @Test
    void oppositeOfNorthIsSouth() {
        assertEquals(Direction.SOUTH, Direction.NORTH.opposite());
    }

    @Test
    void oppositeOfEastIsWest() {
        assertEquals(Direction.WEST, Direction.EAST.opposite());
    }

    @Test
    void oppositeOfSouthIsNorth() {
        assertEquals(Direction.NORTH, Direction.SOUTH.opposite());
    }

    @Test
    void oppositeOfWestIsEast() {
        assertEquals(Direction.EAST, Direction.WEST.opposite());
    }

    @Test
    void northDeltaIsCorrect() {
        assertEquals(0,  Direction.NORTH.dx);
        assertEquals(-1, Direction.NORTH.dy);
    }

    @Test
    void southDeltaIsCorrect() {
        assertEquals(0, Direction.SOUTH.dx);
        assertEquals(1, Direction.SOUTH.dy);
    }

    @Test
    void eastDeltaIsCorrect() {
        assertEquals(1, Direction.EAST.dx);
        assertEquals(0, Direction.EAST.dy);
    }

    @Test
    void westDeltaIsCorrect() {
        assertEquals(-1, Direction.WEST.dx);
        assertEquals(0,  Direction.WEST.dy);
    }
}
