package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GarageTest {

    @Test
    void garageStoresTile() {
        Tile tile = new Tile(3, 3);
        Garage g = new Garage(tile);
        assertEquals(tile, g.getTile());
    }

    @Test
    void addVehicleIncreasesCount() {
        Garage g = new Garage(new Tile(0, 0));
        g.addVehicle(new MiniBus());
        assertEquals(1, g.getVehicles().size());
    }

    @Test
    void addSameVehicleTwiceDoesNotDuplicate() {
        Garage g = new Garage(new Tile(0, 0));
        MiniBus bus = new MiniBus();
        g.addVehicle(bus);
        g.addVehicle(bus);
        assertEquals(1, g.getVehicles().size());
    }

    @Test
    void removeVehicleDecreasesCount() {
        Garage g = new Garage(new Tile(0, 0));
        MiniBus bus = new MiniBus();
        g.addVehicle(bus);
        g.removeVehicle(bus);
        assertEquals(0, g.getVehicles().size());
    }

    @Test
    void addNullVehicleDoesNotCrash() {
        Garage g = new Garage(new Tile(0, 0));
        g.addVehicle(null);
        assertEquals(0, g.getVehicles().size());
    }
}
