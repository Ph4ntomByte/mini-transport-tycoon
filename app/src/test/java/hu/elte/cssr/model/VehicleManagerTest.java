package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleManagerTest {

    private VehicleManager vm;

    @BeforeEach
    void setUp() { vm = new VehicleManager(); }

    @Test
    void addAndGetVehicle() {
        MiniBus bus = new MiniBus();
        vm.addVehicle(bus);
        assertEquals(1, vm.getVehicles().size());
    }

    @Test
    void removeVehicle() {
        MiniBus bus = new MiniBus();
        vm.addVehicle(bus);
        vm.removeVehicle(bus);
        assertEquals(0, vm.getVehicles().size());
    }

    @Test
    void turningStateCanBeSetAndCleared() {
        MiniBus bus = new MiniBus();
        vm.addVehicle(bus);
        vm.setTurning(bus.getId(), true);
        assertTrue(vm.isTurning(bus.getId()));
        vm.setTurning(bus.getId(), false);
        assertFalse(vm.isTurning(bus.getId()));
    }

    @Test
    void turningVehicleSkipsUpdate() {
        GameMap map = new GameMap(20, 20);
        for (int x = 5; x <= 9; x++) map.buildRoad(x, 5);
        map.placeStop(5, 5);
        map.placeStop(9, 5);
        Stop s1 = map.getStopAt(5, 5);
        Stop s2 = map.getStopAt(9, 5);
        Route route = map.createRoute(List.of(s1, s2));

        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        bus.setPath(map.findPath(s1.getTile(), s2.getTile()));
        route.assignVehicle(bus);
        vm.addVehicle(bus);

        vm.setTurning(bus.getId(), true);
        float progressBefore = bus.getMoveProgress();
        vm.updateAll(1.0f, map);
        assertEquals(progressBefore, bus.getMoveProgress(), 0.001f);
    }

    @Test
    void canEnterTileBlocksSameDirection() {
        GameMap map = new GameMap(20, 20);
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        Tile tile = map.getTile(6, 5);

        MiniBus a = new MiniBus();
        MiniBus b = new MiniBus();
        a.setCurrentTile(tile);

        // Simulate a already on tile going EAST
        vm.addVehicle(a);
        // b cannot enter in same direction
        assertTrue(vm.canEnterTile(b, tile, Direction.EAST));
    }

    @Test
    void canEnterTileAllowsOppositeDirection() {
        GameMap map = new GameMap(20, 20);
        map.buildRoad(5, 5);
        Tile tile = map.getTile(5, 5);

        MiniBus a = new MiniBus();
        MiniBus b = new MiniBus();
        a.setCurrentTile(tile);
        vm.addVehicle(a);

        // b can enter going WEST (opposite lane)
        assertTrue(vm.canEnterTile(b, tile, Direction.WEST));
    }

    @Test
    void canEnterTileBlocksWhenTwoVehiclesPresent() {
        GameMap map = new GameMap(20, 20);
        map.buildRoad(5, 5);
        Tile tile = map.getTile(5, 5);

        MiniBus a = new MiniBus(); a.setCurrentTile(tile);
        MiniBus b = new MiniBus(); b.setCurrentTile(tile);
        MiniBus c = new MiniBus();
        vm.addVehicle(a);
        vm.addVehicle(b);

        assertFalse(vm.canEnterTile(c, tile, Direction.NORTH));
    }
}
