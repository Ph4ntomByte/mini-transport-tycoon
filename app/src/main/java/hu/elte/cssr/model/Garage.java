package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.List;

public class Garage {
    private final Tile tile;
    private final List<Vehicle> vehicles;

    public Garage (Tile tile) {
        this.tile = tile;
        this.vehicles = new ArrayList<>();
    }

    public Tile getTile() {
        return tile;
    }

    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    public void addVehicle (Vehicle vehicle) {
        if (vehicle !=  null && !vehicle.contains(vehicle)) {
            vehicle.add(vehicle);
        }
    }

    public void removeVehicle (Vehicle vehicle) {
        vehicle.removes(vehicle);
    }
}