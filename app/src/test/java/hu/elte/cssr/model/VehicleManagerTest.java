package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleManagerTest {
    private VehicleManager manager;
    private GameMap map;

    @BeforeEach
    void setUp() {
        manager = new VehicleManager();
        map = new GameMap(20, 20);
    }

    @Test
    void addAndRemoveVehicle() {
        SmallTruck truck = new SmallTruck();
        manager.addVehicle(truck);
        assertEquals(1, manager.getVehicles().size());
        manager.removeVehicle(truck);
        assertEquals(0, manager.getVehicles().size());
    }

    @Test
    void getVehiclesOnTile() {
        Tile tile = new Tile(3, 3);
        SmallTruck truck = new SmallTruck();
        truck.setCurrentTile(tile);
        manager.addVehicle(truck);

        List<Vehicle> onTile = manager.getVehiclesOnTile(tile);
        assertEquals(1, onTile.size());
        assertEquals(truck, onTile.get(0));
    }

    @Test
    void canEnterTileBlocksSameDirection() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        map.buildRoad(2, 0);

        Tile targetTile = map.getTile(1, 0);

        SmallTruck truck1 = new SmallTruck();
        truck1.setCurrentTile(map.getTile(0, 0));

        Stop s1 = new Stop(map.getTile(0, 0));
        Stop s2 = new Stop(map.getTile(2, 0));
        Route route = new Route();
        route.addStop(s1);
        route.addStop(s2);
        truck1.setCurrentRoute(route);
        truck1.setCurrentTargetStop(s2);
        truck1.setPath(List.of(map.getTile(0, 0), map.getTile(1, 0), map.getTile(2, 0)));

        truck1.update(1.5f, manager);
        assertEquals(targetTile, truck1.getCurrentTile());
        assertEquals(Direction.EAST, truck1.getTravelDirection());

        manager.addVehicle(truck1);

        SmallTruck truck2 = new SmallTruck();
        assertFalse(manager.canEnterTile(truck2, targetTile, Direction.EAST));
    }

    @Test
    void canEnterTileAllowsDifferentDirection() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        map.buildRoad(2, 0);

        Tile targetTile = map.getTile(1, 0);

        SmallTruck truck1 = new SmallTruck();
        truck1.setCurrentTile(map.getTile(0, 0));
        Stop s1 = new Stop(map.getTile(0, 0));
        Stop s2 = new Stop(map.getTile(2, 0));
        Route route = new Route();
        route.addStop(s1);
        route.addStop(s2);
        truck1.setCurrentRoute(route);
        truck1.setCurrentTargetStop(s2);
        truck1.setPath(List.of(map.getTile(0, 0), map.getTile(1, 0), map.getTile(2, 0)));
        truck1.update(1.5f, manager);

        manager.addVehicle(truck1);

        SmallTruck truck2 = new SmallTruck();
        assertTrue(manager.canEnterTile(truck2, targetTile, Direction.NORTH));
    }

    @Test
    void canEnterEmptyTile() {
        Tile tile = new Tile(5, 5);
        SmallTruck truck = new SmallTruck();
        assertTrue(manager.canEnterTile(truck, tile, Direction.EAST));
    }

    @Test
    void vehicleSelfDoesNotBlockItself() {
        Tile tile = new Tile(5, 5);
        SmallTruck truck = new SmallTruck();
        truck.setCurrentTile(tile);
        manager.addVehicle(truck);
        assertTrue(manager.canEnterTile(truck, tile, Direction.EAST));
    }

    @Test
    void intersectionUsesFirstComeFirstServed() {
        map.buildRoad(0, 1);
        map.buildRoad(1, 1);
        map.buildRoad(2, 1);
        map.buildRoad(1, 0);
        map.buildRoad(1, 2);

        SmallTruck westToEast = new SmallTruck();
        westToEast.setCurrentTile(map.getTile(0, 1));
        Route routeA = new Route();
        Stop a0 = new Stop(map.getTile(0, 1));
        Stop a1 = new Stop(map.getTile(2, 1));
        routeA.addStop(a0);
        routeA.addStop(a1);
        westToEast.setCurrentRoute(routeA);
        westToEast.setCurrentTargetStop(a1);
        westToEast.setPath(List.of(map.getTile(0, 1), map.getTile(1, 1), map.getTile(2, 1)));

        SmallTruck northToSouth = new SmallTruck();
        northToSouth.setCurrentTile(map.getTile(1, 0));
        Route routeB = new Route();
        Stop b0 = new Stop(map.getTile(1, 0));
        Stop b1 = new Stop(map.getTile(1, 2));
        routeB.addStop(b0);
        routeB.addStop(b1);
        northToSouth.setCurrentRoute(routeB);
        northToSouth.setCurrentTargetStop(b1);
        northToSouth.setPath(List.of(map.getTile(1, 0), map.getTile(1, 1), map.getTile(1, 2)));

        manager.addVehicle(westToEast);
        manager.addVehicle(northToSouth);

        manager.updateAll(1.5f, map);
        assertEquals(map.getTile(1, 1), westToEast.getCurrentTile());
        assertEquals(map.getTile(1, 0), northToSouth.getCurrentTile());

        manager.updateAll(1.5f, map);
        assertEquals(map.getTile(2, 1), westToEast.getCurrentTile());
        assertEquals(map.getTile(1, 1), northToSouth.getCurrentTile());
    }
}
