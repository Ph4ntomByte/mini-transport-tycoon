package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class VehicleManagerTest {

    private VehicleManager vm;
    private GameMap map;

    @BeforeEach
    void setUp() {
        vm  = new VehicleManager();
        map = new GameMap(20, 20);
        for (int x = 5; x <= 12; x++) map.buildRoad(x, 5);
    }


    @Test
    void addVehicleIncreasesCount() {
        vm.addVehicle(new MiniBus());
        assertEquals(1, vm.getVehicles().size());
    }

    @Test
    void removeVehicleDecreasesCount() {
        MiniBus bus = new MiniBus();
        vm.addVehicle(bus);
        vm.removeVehicle(bus);
        assertEquals(0, vm.getVehicles().size());
    }

    @Test
    void removeVehicleCleansUpRouteGarageAndTile() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        Garage garage = new Garage(map.getTile(6, 5));
        garage.addVehicle(bus);
        route.assignVehicle(bus);

        vm.addVehicle(bus);
        vm.removeVehicle(bus);

        assertNull(bus.getCurrentTile());
        assertNull(bus.getCurrentRoute());
        assertNull(bus.getHomeGarage());
        assertNull(route.getAssignedVehicle());
        assertEquals(0, garage.getVehicles().size());
        assertTrue(vm.getVehiclesOnTile(s1.getTile()).isEmpty());
    }

    @Test
    void getVehiclesReturnsAll() {
        vm.addVehicle(new MiniBus());
        vm.addVehicle(new SmallTruck());
        assertEquals(2, vm.getVehicles().size());
    }


    @Test
    void isTurningFalseByDefault() {
        MiniBus bus = new MiniBus();
        vm.addVehicle(bus);
        assertFalse(vm.isTurning(bus.getId()));
    }

    @Test
    void setTurningTrueAndFalse() {
        MiniBus bus = new MiniBus();
        vm.addVehicle(bus);
        vm.setTurning(bus.getId(), true);
        assertTrue(vm.isTurning(bus.getId()));
        vm.setTurning(bus.getId(), false);
        assertFalse(vm.isTurning(bus.getId()));
    }

    @Test
    void turningVehicleSkipsMovementUpdate() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        bus.setPath(map.findPath(s1.getTile(), s2.getTile()));
        route.assignVehicle(bus);
        vm.addVehicle(bus);
        vm.setTurning(bus.getId(), true);
        float before = bus.getMoveProgress();
        vm.updateAll(1.0f, map);
        assertEquals(before, bus.getMoveProgress(), 0.001f);
    }


    @Test
    void updateAllComputesPathWhenMissing() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        // No path set — updateAll should compute it
        route.assignVehicle(bus);
        vm.addVehicle(bus);
        vm.updateAll(0.01f, map);
        assertNotNull(bus.getPath());
    }

    @Test
    void updateAllDoesNotComputePathWhenAlreadySet() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        List<Tile> path = map.findPath(s1.getTile(), s2.getTile());
        bus.setPath(path);
        route.assignVehicle(bus);
        vm.addVehicle(bus);
        vm.updateAll(0.01f, map);
        assertEquals(path, bus.getPath());
    }

    @Test
    void updateAllMovesVehicleAlongPath() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        bus.setPath(map.findPath(s1.getTile(), s2.getTile()));
        route.assignVehicle(bus);
        vm.addVehicle(bus);
        Tile start = bus.getCurrentTile();
        for (int i = 0; i < 20; i++) vm.updateAll(1.0f, map);
        assertNotEquals(start, bus.getCurrentTile());
    }

    @Test
    void vehicleWithNoRouteNotMoved() {
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(map.getTile(5, 5));
        vm.addVehicle(bus);
        Tile before = bus.getCurrentTile();
        vm.updateAll(5.0f, map);
        assertEquals(before, bus.getCurrentTile());
    }


    @Test
    void updateAllAdvancesToNextStopAtEndOfPath() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        bus.setPath(map.findPath(s1.getTile(), s2.getTile()));
        route.assignVehicle(bus);
        vm.addVehicle(bus);
        // Drive all the way to s2
        for (int i = 0; i < 30; i++) vm.updateAll(1.0f, map);
        // After arriving at s2, vehicle should now target s1 (circular route)
        assertEquals(s1, bus.getCurrentTargetStop());
    }


    @Test
    void getVehiclesOnTileReturnsCorrectVehicles() {
        Tile t1 = map.getTile(5, 5);
        Tile t2 = map.getTile(6, 5);
        MiniBus a = new MiniBus(); a.setCurrentTile(t1);
        MiniBus b = new MiniBus(); b.setCurrentTile(t2);
        vm.addVehicle(a);
        vm.addVehicle(b);
        assertEquals(1, vm.getVehiclesOnTile(t1).size());
        assertEquals(a, vm.getVehiclesOnTile(t1).get(0));
    }

    @Test
    void getVehiclesOnTileReturnsEmptyForUnoccupiedTile() {
        assertTrue(vm.getVehiclesOnTile(map.getTile(5, 5)).isEmpty());
    }

    @Test
    void canEnterEmptyTile() {
        assertTrue(vm.canEnterTile(new MiniBus(), map.getTile(8, 5), Direction.EAST));
    }

    @Test
    void blockedByTwoOtherVehicles() {
        Tile tile = map.getTile(8, 5);
        MiniBus a = new MiniBus(); a.setCurrentTile(tile);
        MiniBus b = new MiniBus(); b.setCurrentTile(tile);
        MiniBus c = new MiniBus();
        vm.addVehicle(a); vm.addVehicle(b);
        assertFalse(vm.canEnterTile(c, tile, Direction.NORTH));
    }

    @Test
    void fasterVehicleCanEnterBehindSlower() {
        Tile tile = map.getTile(8, 5);
        LargeTruck slow = new LargeTruck(); // speed 0.7
        slow.setCurrentTile(tile);
        vm.addVehicle(slow);
        SmallTruck fast = new SmallTruck(); // speed 1.0 > 0.7
        assertTrue(vm.canEnterTile(fast, tile, Direction.EAST));
    }

    @Test
    void oppositeDirectionAllowedOnSameTile() {
        Tile tile = map.getTile(8, 5);
        MiniBus eastBus = new MiniBus();
        eastBus.setCurrentTile(tile);
        vm.addVehicle(eastBus);
        MiniBus westBus = new MiniBus();
        // WEST is opposite direction — different lane, allowed
        assertTrue(vm.canEnterTile(westBus, tile, Direction.WEST));
    }

    @Test
    void toastCallbackCanBeSet() {
        assertDoesNotThrow(() -> vm.setToastCallback((msg, income) -> {}));
    }
}