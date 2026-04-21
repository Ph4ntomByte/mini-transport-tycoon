package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RoadTest {

    @Test
    void tileIsStoredCorrectly() {
        Tile t = new Tile(3, 4);
        Road r = new Road(t);
        assertEquals(t, r.getTile());
    }

    @Test
    void defaultSpeedLimitIsOne() {
        Road r = new Road(new Tile(0, 0));
        assertEquals(1, r.getSpeedLimit());
    }

    @Test
    void speedLimitCanBeSet() {
        Road r = new Road(new Tile(0, 0));
        r.setSpeedLimit(5);
        assertEquals(5, r.getSpeedLimit());
    }

    @Test
    void connectAndGetConnection() {
        Road a = new Road(new Tile(0, 0));
        Road b = new Road(new Tile(1, 0));
        a.connect(Direction.EAST, b);
        assertEquals(b, a.getConnection(Direction.EAST));
    }

    @Test
    void noConnectionReturnsNull() {
        Road r = new Road(new Tile(0, 0));
        assertNull(r.getConnection(Direction.NORTH));
    }

    @Test
    void notIntersectionWithTwoConnections() {
        Road a = new Road(new Tile(0, 0));
        Road b = new Road(new Tile(1, 0));
        Road c = new Road(new Tile(0, 1));
        a.connect(Direction.EAST, b);
        a.connect(Direction.SOUTH, c);
        assertFalse(a.isIntersection());
    }

    @Test
    void isIntersectionWithThreeConnections() {
        Road a = new Road(new Tile(1, 1));
        a.connect(Direction.NORTH, new Road(new Tile(1, 0)));
        a.connect(Direction.EAST,  new Road(new Tile(2, 1)));
        a.connect(Direction.SOUTH, new Road(new Tile(1, 2)));
        assertTrue(a.isIntersection());
    }

    @Test
    void getConnectionsReturnsAllConnections() {
        Road a = new Road(new Tile(0, 0));
        Road b = new Road(new Tile(1, 0));
        a.connect(Direction.EAST, b);
        assertEquals(1, a.getConnections().size());
    }
}