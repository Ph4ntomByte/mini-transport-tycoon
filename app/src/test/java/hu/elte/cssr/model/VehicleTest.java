package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {

    private GameMap map;
    private VehicleManager vm;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
        vm  = new VehicleManager();
        for (int x = 5; x <= 12; x++) map.buildRoad(x, 5);
    }

    @Test void idIsPositive()              { assertTrue(new MiniBus().getId() > 0); }
    @Test void idsAreUnique()              { assertNotEquals(new MiniBus().getId(), new MiniBus().getId()); }
    @Test void speedIsPositive()           { assertTrue(new MiniBus().getSpeed() > 0); }
    @Test void capacityIsPositive()        { assertTrue(new MiniBus().getCapacity() > 0); }
    @Test void maintenanceCostPositive()   { assertTrue(new MiniBus().getMaintenanceCost() > 0); }
    @Test void initialCargoIsZero()        { assertEquals(0, new MiniBus().getCargo()); }
    @Test void initialAgeIsZero()          { assertEquals(0, new MiniBus().getAge()); }
    @Test void initialPathIsNull()         { assertNull(new MiniBus().getPath()); }
    @Test void initialTravelDirectionNull(){ assertNull(new MiniBus().getTravelDirection()); }
    @Test void needsMaintenanceFalse()     { assertFalse(new MiniBus().needsMaintenance()); }

    @Test
    void setAndGetCurrentTile() {
        Tile t = map.getTile(5, 5);
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(t);
        assertEquals(t, bus.getCurrentTile());
    }

    @Test
    void setAndGetCurrentRoute() {
        Route r = new Route();
        MiniBus bus = new MiniBus();
        bus.setCurrentRoute(r);
        assertEquals(r, bus.getCurrentRoute());
    }

    @Test
    void setAndGetCurrentTargetStop() {
        Stop s = new Stop(new Tile(0, 0));
        MiniBus bus = new MiniBus();
        bus.setCurrentTargetStop(s);
        assertEquals(s, bus.getCurrentTargetStop());
    }

    @Test
    void setPathResetsIndexAndProgress() {
        MiniBus bus = new MiniBus();
        bus.setPath(List.of(map.getTile(5,5), map.getTile(6,5)));
        assertEquals(0, bus.getPathIndex());
        assertEquals(0f, bus.getMoveProgress(), 0.001f);
    }

    // ── update — no movement without route ───────────────────────────────────

    @Test
    void updateDoesNothingWithoutRoute() {
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(map.getTile(5, 5));
        Tile before = bus.getCurrentTile();
        bus.update(5.0f, vm);
        assertEquals(before, bus.getCurrentTile());
    }

    @Test
    void updateDoesNothingWithoutPath() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));
        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        route.assignVehicle(bus);
        vm.addVehicle(bus);
        // No path set — vehicle should not move
        Tile before = bus.getCurrentTile();
        bus.update(1.0f, vm);
        assertEquals(before, bus.getCurrentTile());
    }

    @Test
    void vehicleMovesAlongPath() {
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
        for (int i = 0; i < 20; i++) bus.update(1.0f, vm);
        assertNotEquals(start, bus.getCurrentTile());
    }

    @Test
    void blockedVehicleClampsMoveProgress() {
        Stop s1 = map.buildStop(5, 5);
        Stop s2 = map.buildStop(12, 5);
        Route route = map.createRoute(List.of(s1, s2));

        MiniBus blocker1 = new MiniBus();
        MiniBus blocker2 = new MiniBus();
        Tile nextTile = map.getTile(6, 5);
        blocker1.setCurrentTile(nextTile);
        blocker2.setCurrentTile(nextTile);
        vm.addVehicle(blocker1);
        vm.addVehicle(blocker2);

        MiniBus bus = new MiniBus();
        bus.setCurrentTile(s1.getTile());
        bus.setCurrentTargetStop(s2);
        bus.setPath(map.findPath(s1.getTile(), s2.getTile()));
        route.assignVehicle(bus);
        vm.addVehicle(bus);

        bus.update(2.0f, vm);
        assertTrue(bus.getMoveProgress() <= 1.0f);
    }

    @Test
    void loadCargoFillsToCapacity() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.IRON_ORE, 100);
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        truck.loadCargo(stop);
        assertEquals(truck.getCapacity(), truck.getCargo());
    }

    @Test
    void loadCargoDoesNothingWhenFull() {
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.IRON_ORE, 100);
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        truck.loadCargo(stop);
        int before = truck.getCargo();
        stop.loadGoods(GoodsType.IRON_ORE, 100);
        truck.loadCargo(stop); // space <= 0 — should do nothing
        assertEquals(before, truck.getCargo());
    }

    @Test
    void unloadCargoDepositsToStop() {
        Stop src = new Stop(new Tile(0, 0));
        src.loadGoods(GoodsType.IRON_ORE, 5);
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        truck.loadCargo(src);
        Stop dest = new Stop(new Tile(1, 1));
        truck.unloadCargo(dest);
        assertEquals(0, truck.getCargo());
        assertEquals(5, dest.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void unloadCargoDoesNothingWhenEmpty() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        Stop dest = new Stop(new Tile(1, 1));
        int result = truck.unloadCargo(dest);
        assertEquals(0, result);
        assertEquals(0, dest.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void unloadCargoFiresDeliveryCallback() {
        Stop src = new Stop(new Tile(0, 0));
        src.loadGoods(GoodsType.IRON_ORE, 5);
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        truck.loadCargo(src);
        int[] fired = {0};
        truck.setOnDeliveryCallback((g, amt) -> fired[0] = amt);
        truck.unloadCargo(new Stop(new Tile(1, 1)));
        assertEquals(5, fired[0]);
    }

    @Test
    void unloadCargoCallbackNotFiredWhenEmpty() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        boolean[] fired = {false};
        truck.setOnDeliveryCallback((g, amt) -> fired[0] = true);
        truck.unloadCargo(new Stop(new Tile(0, 0)));
        assertFalse(fired[0]);
    }

    @Test
    void vehicleTravelDirectionEast() {
        for (int x = 5; x <= 10; x++) map.buildRoad(x, 8);
        Stop s1 = map.buildStop(5, 8);
        Stop s2 = map.buildStop(10, 8);
        Route r = map.createRoute(List.of(s1, s2));
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        truck.setCurrentTile(s1.getTile());
        truck.setCurrentTargetStop(s2);
        truck.setPath(map.findPath(s1.getTile(), s2.getTile()));
        r.assignVehicle(truck);
        vm.addVehicle(truck);
        for (int i = 0; i < 5; i++) truck.update(1.0f, vm);
        assertEquals(Direction.EAST, truck.getTravelDirection());
    }

    @Test
    void vehicleTravelDirectionSouth() {
        for (int y = 5; y <= 10; y++) map.buildRoad(8, y);
        Stop s1 = map.buildStop(8, 5);
        Stop s2 = map.buildStop(8, 10);
        Route r = map.createRoute(List.of(s1, s2));
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        truck.setCurrentTile(s1.getTile());
        truck.setCurrentTargetStop(s2);
        truck.setPath(map.findPath(s1.getTile(), s2.getTile()));
        r.assignVehicle(truck);
        vm.addVehicle(truck);
        for (int i = 0; i < 5; i++) truck.update(1.0f, vm);
        assertEquals(Direction.SOUTH, truck.getTravelDirection());
    }

    // vehicle subtypes

    @Test void miniBusTypeName()    { assertEquals("Mini Bus",    new MiniBus().getTypeName()); }
    @Test void coachBusTypeName()   { assertEquals("Coach Bus",   new CoachBus().getTypeName()); }
    @Test void smallTruckTypeName() { assertEquals("Small Truck", new SmallTruck().getTypeName()); }
    @Test void largeTruckTypeName() { assertEquals("Large Truck", new LargeTruck().getTypeName()); }

    @Test void miniBusAcceptsPassengers()   { assertEquals(GoodsType.PASSENGERS, new MiniBus().getAcceptedGoods()); }
    @Test void coachBusAcceptsPassengers()  { assertEquals(GoodsType.PASSENGERS, new CoachBus().getAcceptedGoods()); }
    @Test void smallTruckDefaultGoods()     { assertEquals(GoodsType.IRON_ORE,   new SmallTruck().getAcceptedGoods()); }
    @Test void largeTruckCustomGoods()      { assertEquals(GoodsType.COAL,       new LargeTruck(GoodsType.COAL).getAcceptedGoods()); }

    @Test void coachBusLargerCapacity()  { assertTrue(new CoachBus().getCapacity()   > new MiniBus().getCapacity()); }
    @Test void largeTruckLargerCapacity(){ assertTrue(new LargeTruck().getCapacity() > new SmallTruck().getCapacity()); }
    @Test void coachBusSlower()          { assertTrue(new CoachBus().getSpeed()      < new MiniBus().getSpeed()); }
    @Test void largeTruckSlower()        { assertTrue(new LargeTruck().getSpeed()    < new SmallTruck().getSpeed()); }
}