package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StopTest {

    @Test
    void loadGoodsIncreasesWaiting() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.IRON_ORE, 10);
        assertEquals(10, stop.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void unloadGoodsDecreasesWaiting() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.WOOD, 10);
        int taken = stop.unloadGoods(GoodsType.WOOD, 7);
        assertEquals(7, taken);
        assertEquals(3, stop.getWaitingGoods(GoodsType.WOOD));
    }

    @Test
    void unloadMoreThanAvailableReturnsAvailable() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.STEEL, 3);
        int taken = stop.unloadGoods(GoodsType.STEEL, 10);
        assertEquals(3, taken);
        assertEquals(0, stop.getWaitingGoods(GoodsType.STEEL));
    }

    @Test
    void passengersHandledSeparately() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.PASSENGERS, 15);
        assertEquals(15, stop.getWaitingPassengers());
        assertEquals(15, stop.getWaitingGoods(GoodsType.PASSENGERS));

        int taken = stop.unloadGoods(GoodsType.PASSENGERS, 10);
        assertEquals(10, taken);
        assertEquals(5, stop.getWaitingPassengers());
    }

    @Test
    void multipleGoodsTypesIndependent() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.IRON_ORE, 5);
        stop.loadGoods(GoodsType.WOOD, 3);
        assertEquals(5, stop.getWaitingGoods(GoodsType.IRON_ORE));
        assertEquals(3, stop.getWaitingGoods(GoodsType.WOOD));
        assertEquals(0, stop.getWaitingGoods(GoodsType.COAL));
    }

    @Test
    void getTileReturnsCorrectTile() {
        Tile tile = new Tile(5, 10);
        Stop stop = new Stop(tile);
        assertEquals(tile, stop.getTile());
    }
}
