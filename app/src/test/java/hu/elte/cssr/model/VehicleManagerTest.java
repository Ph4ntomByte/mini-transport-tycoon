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
    void canEnterTileAllowsSameDirectionWhenFaster() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        map.buildRoad(2, 0);

        Tile targetTile = map.getTile(1, 0);

        SmallTruck slowerTruck = new SmallTruck();
        slowerTruck.setCurrentTile(map.getTile(0, 0));
        Stop s1 = new Stop(map.getTile(0, 0));
        Stop s2 = new Stop(map.getTile(2, 0));
        Route route = new Route();
        route.addStop(s1);
        route.addStop(s2);
        slowerTruck.setCurrentRoute(route);
        slowerTruck.setCurrentTargetStop(s2);
        slowerTruck.setPath(List.of(map.getTile(0, 0), targetTile, map.getTile(2, 0)));
        slowerTruck.update(1.5f, manager);
        manager.addVehicle(slowerTruck);

        MiniBus fasterBus = new MiniBus();
        assertTrue(manager.canEnterTile(fasterBus, targetTile, Direction.EAST));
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
    void canEnterTileBlocksThirdVehicle() {
        Tile tile = new Tile(7, 7);

        SmallTruck first = new SmallTruck();
        first.setCurrentTile(tile);
        first.setPath(List.of(new Tile(6, 7), tile));

        SmallTruck second = new SmallTruck();
        second.setCurrentTile(tile);
        second.setPath(List.of(new Tile(8, 7), tile));

        manager.addVehicle(first);
        manager.addVehicle(second);

        SmallTruck third = new SmallTruck();
        assertFalse(manager.canEnterTile(third, tile, Direction.NORTH));
    }
}
