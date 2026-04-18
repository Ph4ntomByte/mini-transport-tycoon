package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {
    private GameMap         map;
    private VehicleManager  vm;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
        vm  = new VehicleManager();
        for (int x = 5; x <= 12; x++) map.buildRoad(x, 5);
        map.placeStop(5, 5);
        map.placeStop(12, 5);
    }

    @Test
    void vehicleStartsWithZeroCargo() {
        MiniBus bus = new MiniBus();
        assertEquals(0, bus.getCargo());
    }

    @Test
    void vehicleIdsAreUnique() {
        MiniBus a = new MiniBus();
        MiniBus b = new MiniBus();
        assertNotEquals(a.getId(), b.getId());
    }

    @Test
    void vehicleMovesAlongPath() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        if (s1 == null) s1 = map.getStopAt(5, 5);
        if (s2 == null) s2 = map.getStopAt(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
 
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        route.assignVehicle(bus);
        vm.addVehicle(bus);
 
        List<Tile> path = map.findPath(s1.getTile(), s2.getTile());
        bus.setPath(path);
 
        Tile startTile = bus.getCurrentTile();
        for (int i = 0; i < 20; i++) bus.update(1.0f, vm);
        assertNotEquals(startTile, bus.getCurrentTile());
    }

    @Test
    void vehicleDoesNotMoveWithoutRoute() {
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(map.getTile(5, 5));
        Tile before = bus.getCurrentTile();
        bus.update(5.0f, vm);
        assertEquals(before, bus.getCurrentTile());
    }

    @Test
    void setPathResetsMoveProgress() {
        MiniBus bus = new MiniBus();
        bus.setPath(List.of(map.getTile(5, 5), map.getTile(6, 5)));
        assertEquals(0, bus.getPathIndex());
        assertEquals(0f, bus.getMoveProgress(), 0.001f);
    }

    @Test
    void needsMaintenanceFalseByDefault() {
        assertFalse(new MiniBus().needsMaintenance());
    }
}
