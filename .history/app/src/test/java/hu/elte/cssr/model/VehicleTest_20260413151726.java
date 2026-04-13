package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {
    private GameMap map;
    private VehicleManager manager;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
        manager = new VehicleManager();
    }

    @Test
    void smallTruckHasCorrectProperties() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        assertEquals(5, truck.getCapacity());
        assertEquals(1.0f, truck.getSpeed());
        assertEquals(10f, truck.getMaintenanceCost());
        assertEquals(GoodsType.IRON_ORE, truck.getAcceptedGoods());
    }

    @Test
    void largeTruckHasCorrectProperties() {
        LargeTruck truck = new LargeTruck(GoodsType.IRON_ORE);
        assertEquals(15, truck.getCapacity());
        assertEquals(0.7f, truck.getSpeed());
        assertEquals(25f, truck.getMaintenanceCost());
    }

    @Test
    void miniBusHasCorrectProperties() {
        MiniBus bus = new MiniBus();
        assertEquals(8, bus.getCapacity());
        assertEquals(1.2f, bus.getSpeed());
        assertEquals(GoodsType.PASSENGERS, bus.getAcceptedGoods());
    }

    @Test
    void coachBusHasCorrectProperties() {
        CoachBus bus = new CoachBus();
        assertEquals(20, bus.getCapacity());
        assertEquals(0.8f, bus.getSpeed());
        assertEquals(GoodsType.PASSENGERS, bus.getAcceptedGoods());
    }

    @Test
    void vehicleLoadsCargo() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.IRON_ORE, 10);

        truck.loadCargo(stop);

        assertEquals(5, truck.getCargo());
        assertEquals(5, stop.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void vehicleUnloadsCargo() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        Stop source = new Stop(new Tile(0, 0));
        source.loadGoods(GoodsType.IRON_ORE, 5);
        truck.loadCargo(source);

        Stop dest = new Stop(new Tile(1, 0));
        truck.unloadCargo(dest);

        assertEquals(0, truck.getCargo());
        assertEquals(5, dest.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void vehicleDoesNotLoadWhenFull() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        Stop stop = new Stop(new Tile(0, 0));
        stop.loadGoods(GoodsType.IRON_ORE, 20);
        truck.loadCargo(stop);
        truck.loadCargo(stop);

        assertEquals(5, truck.getCargo());
        assertEquals(15, stop.getWaitingGoods(GoodsType.IRON_ORE));
    }

    @Test
    void vehicleMovesAlongPath() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        map.buildRoad(2, 0);

        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        Tile start = map.getTile(0, 0);
        Tile end = map.getTile(2, 0);
        truck.setCurrentTile(start);

        List<Tile> path = map.findPath(start, end);
        assertNotNull(path);
        assertEquals(3, path.size());

        truck.setPath(path);

        Route route = new Route();
        Stop s1 = new Stop(map.getTile(0, 0));
        Stop s2 = new Stop(map.getTile(2, 0));
        route.addStop(s1);
        route.addStop(s2);
        truck.setCurrentRoute(route);
        truck.setCurrentTargetStop(s2);

        truck.update(5.0f, manager);

        assertEquals(end, truck.getCurrentTile());
    }

    @Test
    void vehicleNeedsMaintenance() {
        SmallTruck truck = new SmallTruck(GoodsType.IRON_ORE);
        assertFalse(truck.needsMaintenance());
    }

    @Test
    void eachVehicleHasUniqueId() {
        SmallTruck t1 = new SmallTruck(GoodsType.IRON_ORE);
        SmallTruck t2 = new SmallTruck(GoodsType.IRON_ORE);
        assertNotEquals(t1.getId(), t2.getId());
    }
}
