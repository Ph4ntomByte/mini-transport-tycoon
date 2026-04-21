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
        @Test
    void loadPassengersIncreasesWaitingPassengers() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.PASSENGERS, 8);
        assertEquals(8, stop.getWaitingPassengers());
        assertEquals(8, stop.getWaitingGoods(GoodsType.PASSENGERS));
    }
 
    @Test
    void unloadPassengersDecreasesWaitingPassengers() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.PASSENGERS, 10);
        int taken = stop.unloadGoods(GoodsType.PASSENGERS, 6);
        assertEquals(6, taken);
        assertEquals(4, stop.getWaitingPassengers());
    }
 
    @Test
    void unloadMorePassengersThanAvailableReturnsClamped() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.PASSENGERS, 3);
        int taken = stop.unloadGoods(GoodsType.PASSENGERS, 100);
        assertEquals(3, taken);
        assertEquals(0, stop.getWaitingPassengers());
    }
 
    @Test
    void loadingAllowedDefaultTrue() {
        Stop stop = new Stop(new Tile(0, 0));
        assertTrue(stop.isLoadingAllowed());
    }
 
    @Test
    void setLoadingAllowedFalse() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.setLoadingAllowed(false);
        assertFalse(stop.isLoadingAllowed());
    }
 
    @Test
    void unloadGoodsWhenTakenIsZeroDoesNotModifyMap() {
        Stop stop = new Stop(new Tile(0, 0));
        // Nothing loaded — taken should be 0, no crash
        int taken = stop.unloadGoods(GoodsType.COAL, 5);
        assertEquals(0, taken);
        assertEquals(0, stop.getWaitingGoods(GoodsType.COAL));
    }
 
    @Test
    void routesCanBeAddedAndQueried() {
        Stop stop = new Stop(new Tile(0, 0));
        Route r = new Route();
        stop.addRoute(r);
        assertEquals(1, stop.getRoutes().size());
        stop.removeRoute(r);
        assertEquals(0, stop.getRoutes().size());
    }

    @Test
    void cannotPlaceStopOnRoadNotAdjacentToAnything() {
        GameMap map = new GameMap(20, 20);
        map.buildRoad(15, 15); // far from any pre-placed city or facility
        assertFalse(map.canPlaceStop(15, 15));
    }

    @Test
    void canPlaceStopNextToCity() {
        GameMap map = new GameMap(20, 20);
        // Northville placed at (2,2)-(4,4); road at (5,3) is adjacent
        map.buildRoad(5, 3);
        assertTrue(map.canPlaceStop(5, 3));
    }

    @Test
    void deliveryOnlyStopFlagSetForProcessingFacility() {
        GameMap map = new GameMap(20, 20);
        // Iron Mine at w/4, h/2-1 on a 20x20 map = (5, 9)
        // Find the Iron Mine facility
        IndustrialFacility ironMine = null, steelWorks = null;
        for (IndustrialFacility f : map.getFacilities()) {
            if (f.getName().equals("Iron Mine")) ironMine = f;
            if (f.getName().equals("Steel Works")) steelWorks = f;
        }
        assertNotNull(ironMine, "Iron Mine should exist");
        assertNotNull(steelWorks, "Steel Works should exist");

        // Find a tile adjacent to Steel Works and build a road there
        Tile swTile = steelWorks.getOccupiedTiles().get(0);
        int sx = swTile.getX(), sy = swTile.getY();
        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        Stop swStop = null;
        for (int[] d : dirs) {
            int nx = sx + d[0], ny = sy + d[1];
            if (!map.inBounds(nx, ny)) continue;
            if (map.getTile(nx, ny).getType() == TileType.EMPTY) {
                map.buildRoad(nx, ny);
                if (map.canPlaceStop(nx, ny)) {
                    map.placeStop(nx, ny);
                    swStop = map.getStopAt(nx, ny);
                    break;
                }
            }
        }
        if (swStop != null) {
            // Steel Works consumes goods → its adjacent stop should be delivery-only
            assertFalse(swStop.isLoadingAllowed(),
                "Stop adjacent to consuming facility should be delivery-only");
        }
    }

    @Test
    void rawFacilityStopAllowsLoading() {
        GameMap map = new GameMap(20, 20);
        IndustrialFacility ironMine = null;
        for (IndustrialFacility f : map.getFacilities()) {
            if (f.getName().equals("Iron Mine")) { ironMine = f; break; }
        }
        assertNotNull(ironMine);

        Tile imTile = ironMine.getOccupiedTiles().get(0);
        int ix = imTile.getX(), iy = imTile.getY();
        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        for (int[] d : dirs) {
            int nx = ix + d[0], ny = iy + d[1];
            if (!map.inBounds(nx, ny)) continue;
            if (map.getTile(nx, ny).getType() == TileType.EMPTY) {
                map.buildRoad(nx, ny);
                if (map.canPlaceStop(nx, ny)) {
                    map.placeStop(nx, ny);
                    Stop stop = map.getStopAt(nx, ny);
                    assertNotNull(stop);
                    assertTrue(stop.isLoadingAllowed(),
                        "Stop adjacent to raw producer should allow loading");
                    return;
                }
            }
        }
    }
}

