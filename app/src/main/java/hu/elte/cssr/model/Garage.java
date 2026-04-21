package hu.elte.cssr.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Vehicle home base placed on an empty tile adjacent to a road.
 * Holds up to {@code capacity} (5) vehicles. Vehicles return here for periodic maintenance.
 */
public class Garage implements Serializable {

    private final Tile tile;
    private final List<Vehicle> vehicles;

    // 🔥 NEW: capacity (simple but important)
    private final int capacity = 5;

    public Garage(Tile tile) {
        this.tile = tile;
        this.vehicles = new ArrayList<>();
    }

    public Tile getTile() {
        return tile;
    }

    // 🔥 return unmodifiable list (safer)
    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    // =========================
    // ADD VEHICLE (CONTROLLED)
    // =========================
    public boolean addVehicle(Vehicle vehicle) {
        if (vehicle == null) return false;

        // 🔥 capacity check
        if (vehicles.size() >= capacity) return false;

        if (!vehicles.contains(vehicle)) {
            vehicles.add(vehicle);
            vehicle.setHomeGarage(this);
        }

        return true;
    }

    // =========================
    // REMOVE VEHICLE
    // =========================
    public void removeVehicle(Vehicle vehicle) {
        if (vehicle == null) return;

        vehicles.remove(vehicle);

        if (vehicle.getHomeGarage() == this) {
            vehicle.setHomeGarage(null);
        }
    }

    // =========================
    // INFO
    // =========================
    public int getVehicleCount() {
        return vehicles.size();
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isFull() {
        return vehicles.size() >= capacity;
    }

    // =========================
    // MAINTENANCE (BASIC)
    // =========================
    public void serviceVehicles() {
        for (Vehicle v : vehicles) {
            if (v.isReturningToGarage()) {
                // future: repair cost, delay, etc.
            }
        }
    }
}