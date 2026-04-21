package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleControllerTest {

    private GameMap map;
    private Economy economy;
    private VehicleManager vm;
    private VehicleController controller;

    @BeforeEach
    void setUp() {
        map = new GameMap(50, 50);
        economy = new Economy(100_000);
        vm = new VehicleManager();

        controller = new VehicleController(
                map,
                economy,
                vm,
                () -> {},
                (m, i) -> {},
                () -> {}
        );
    }

    private Garage setupGarage() {
        map.buildRoad(5, 5);
        map.placeGarage(5, 6);
        return map.getGarages().get(0);
    }

    private Route setupRoute() {
        map.buildRoad(1, 1);
        map.buildRoad(2, 1);

        map.placeCity(1, 2, 1, 1, "City", 100);

        map.placeStop(1, 1);
        map.placeStop(2, 1);

        List<Stop> stops = map.getStops();
        return map.createRoute(List.of(stops.get(0), stops.get(1)));
    }

    @Test
    void buyVehicleAddsToManager() {
        Garage g = setupGarage();

        Vehicle v = controller.buyVehicleForGarage(g, "MiniBus", null);

        assertNotNull(v);
        assertTrue(vm.getVehicles().contains(v));
    }

    @Test
    void buyVehicleFailsWhenNoGarage() {
        Vehicle v = controller.buyVehicleForGarage(null, "MiniBus", null);

        assertNull(v);
    }

    @Test
    void sellVehicleRemovesFromManager() {
        Garage g = setupGarage();

        Vehicle v = controller.buyVehicleForGarage(g, "MiniBus", null);
        assertNotNull(v);

        boolean result = controller.sellVehicle(v);

        assertTrue(result);
        assertFalse(vm.getVehicles().contains(v));
    }

    @Test
    void assignVehicleStoresRoute() {
        Route r = setupRoute();
        Garage g = setupGarage();

        Vehicle v = controller.buyVehicleForGarage(g, "MiniBus", null);

        boolean result = controller.assignVehicleToRoute(v, r);

        assertTrue(result);
        assertEquals(r, v.getCurrentRoute());
    }

    @Test
    void assignVehicleFailsOnNull() {
        assertFalse(controller.assignVehicleToRoute(null, null));
    }

    @Test
    void assignVehicleFailsIfRouteHasVehicle() {
        Route r = setupRoute();
        Garage g = setupGarage();

        Vehicle v1 = controller.buyVehicleForGarage(g, "MiniBus", null);
        Vehicle v2 = controller.buyVehicleForGarage(g, "MiniBus", null);

        assertTrue(controller.assignVehicleToRoute(v1, r));
        assertFalse(controller.assignVehicleToRoute(v2, r));
    }

    @Test
    void deleteRouteRemovesVehicleFromManager() {
        Route r = setupRoute();
        Garage g = setupGarage();

        Vehicle v = controller.buyVehicleForGarage(g, "MiniBus", null);
        controller.assignVehicleToRoute(v, r);

        controller.deleteRoute(r);

        assertFalse(vm.getVehicles().contains(v));
    }

    @Test
    void hasGarageWorks() {
        assertFalse(controller.hasGarage());
        setupGarage();
        assertTrue(controller.hasGarage());
    }

    @Test
    void buyAndAssignVehicleFlow() {
        Route r = setupRoute();
        setupGarage();

        boolean result = controller.buyAndAssignVehicle(r, "MiniBus", null);

        assertTrue(result);
        assertNotNull(r.getAssignedVehicle());
    }

    @Test
    void removeVehicleFromRouteClearsManagerState() {
        Route r = setupRoute();
        Garage g = setupGarage();

        Vehicle v = controller.buyVehicleForGarage(g, "MiniBus", null);
        controller.assignVehicleToRoute(v, r);

        controller.removeVehicleFromRoute(r);

        assertFalse(vm.getVehicles().contains(v));
    }

    @Test
    void isAdjacentToCityWorks() {
        map.buildRoad(10, 10);
        map.placeCity(11, 10, 1, 1, "City", 100);

        map.placeStop(10, 10);
        Stop s = map.getStops().get(0);

        assertTrue(controller.isAdjacentToCity(s));
    }
}