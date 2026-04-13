package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

class StopTest {

    private Stop stop;

    @BeforeEach
    void setUp() {
        stop = new Stop(new Tile(1, 1));
    }

    @Test
    void tileIsStoredCorrectly() {
        assertEquals(1, stop.getTile().getX());
        assertEquals(1, stop.getTile().getY());
    }

    @Test
    void loadAndUnloadGoods() {
        stop.loadGoods(GoodsType.IRON_ORE, 10);
        assertEquals(10, stop.getWaitingGoods(GoodsType.IRON_ORE));
        int taken = stop.unloadGoods(GoodsType.IRON_ORE, 4);
        assertEquals(4, taken);
        assertEquals(6, stop.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void loadAndUnloadPassengers() {
        stop.loadGoods(GoodsType.PASSENGERS, 5);
        assertEquals(5, stop.getWaitingPassengers());
        stop.unloadGoods(GoodsType.PASSENGERS, 3);
        assertEquals(2, stop.getWaitingPassengers());
    }

    @Test
    void unloadMoreThanAvailableReturnsAvailable() {
        stop.loadGoods(GoodsType.WOOD, 3);
        int taken = stop.unloadGoods(GoodsType.WOOD, 100);
        assertEquals(3, taken);
        assertEquals(0, stop.getWaitingGoods(GoodsType.WOOD));
    }

    @Test
    void addAndRemoveRoute() {
        Route route = new Route();
        stop.addRoute(route);
        assertEquals(1, stop.getRoutes().size());
        stop.removeRoute(route);
        assertEquals(0, stop.getRoutes().size());
    }

    @Test
    void addSameRouteTwiceDoesNotDuplicate() {
        Route route = new Route();
        stop.addRoute(route);
        stop.addRoute(route);
        assertEquals(1, stop.getRoutes().size());
    }
}
