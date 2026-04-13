package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RouteTest {

    @Test
    void addStopIncreasesSize() {
        Route route = new Route();
        Stop s1 = new Stop(new Tile(0, 0));
        Stop s2 = new Stop(new Tile(1, 0));
        route.addStop(s1);
        route.addStop(s2);
        assertEquals(2, route.getStops().size());
    }

    @Test
    void removeStopDecreasesSize() {
        Route route = new Route();
        Stop s1 = new Stop(new Tile(0, 0));
        route.addStop(s1);
        route.removeStop(s1);
        assertEquals(0, route.getStops().size());
    }

    @Test
    void getNextStopIsCircular() {
        Route route = new Route();
        Stop s1 = new Stop(new Tile(0, 0));
        Stop s2 = new Stop(new Tile(1, 0));
        Stop s3 = new Stop(new Tile(2, 0));
        route.addStop(s1);
        route.addStop(s2);
        route.addStop(s3);

        assertEquals(s2, route.getNextStop(s1));
        assertEquals(s3, route.getNextStop(s2));
        assertEquals(s1, route.getNextStop(s3));
    }

    @Test
    void getNextStopReturnsFirstWhenCurrentNotInRoute() {
        Route route = new Route();
        Stop s1 = new Stop(new Tile(0, 0));
        route.addStop(s1);

        Stop unknown = new Stop(new Tile(5, 5));
        assertEquals(s1, route.getNextStop(unknown));
    }

    @Test
    void getNextStopReturnsNullForEmptyRoute() {
        Route route = new Route();
        assertNull(route.getNextStop(new Stop(new Tile(0, 0))));
    }

    @Test
    void assignVehicleSetsRouteOnVehicle() {
        Route route = new Route();
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        route.assignVehicle(truck);
        assertEquals(truck, route.getAssignedVehicle());
        assertEquals(route, truck.getCurrentRoute());
    }

    @Test
    void stopKnowsItsRoutes() {
        Route route = new Route();
        Stop s1 = new Stop(new Tile(0, 0));
        route.addStop(s1);
        assertTrue(s1.getRoutes().contains(route));
    }
}
