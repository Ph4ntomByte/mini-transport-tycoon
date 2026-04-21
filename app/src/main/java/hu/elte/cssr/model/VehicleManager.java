package hu.elte.cssr.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages the active vehicle list. Drives per-tick movement, pathfinding requests,
 * arrival detection, and tile collision/traffic-light blocking checks.
 */
public class VehicleManager implements Serializable {

    private final List<Vehicle> vehicles;

    // Transient: runtime-only turning state, not persisted across save/load
    private transient Set<Integer> turningVehicles;
    // Transient: reassigned by GameController after load (captures JavaFX refs)
    private transient java.util.function.BiConsumer<String,Boolean> toastCallback;

    public void setToastCallback(java.util.function.BiConsumer<String,Boolean> cb) {
        this.toastCallback = cb;
    }

    private void toast(String msg, boolean income) {
        if (toastCallback != null) toastCallback.accept(msg, income);
    }

    public VehicleManager() {
        this.vehicles = new ArrayList<>();
        this.turningVehicles = new HashSet<>();
    }

    private Set<Integer> turningSet() {
        if (turningVehicles == null) turningVehicles = new HashSet<>();
        return turningVehicles;
    }

    public void setTurning(int vehicleId, boolean turning) {
        if (turning) turningSet().add(vehicleId);
        else turningSet().remove(vehicleId);
    }

    public boolean isTurning(int vehicleId) {
        return turningSet().contains(vehicleId);
    }

    public void addVehicle(Vehicle vehicle) {
        if (vehicle != null && !vehicles.contains(vehicle)) {
            vehicles.add(vehicle);
        }
    }

    public void removeVehicle(Vehicle vehicle) {
        if (vehicle == null) return;

        vehicles.remove(vehicle);

        if (vehicle.getHomeGarage() != null) {
            vehicle.getHomeGarage().removeVehicle(vehicle);
        }

        if (vehicle.getCurrentRoute() != null) {
            Route route = vehicle.getCurrentRoute();
            if (route.getAssignedVehicle() == vehicle) {
                route.assignVehicle(null);
            }
            vehicle.setCurrentRoute(null);
        }

        vehicle.setCurrentTile(null);
    }

    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    // =========================
    // CLEAN UPDATE LOOP
    // =========================
    public void updateAll(float deltaTime, GameMap gameMap) {

        for (Vehicle vehicle : vehicles) {

            // 🔥 if vehicle is not on route, skip route logic
            if (vehicle.getCurrentRoute() == null) {
                // Still update for maintenance/garage logic
                if (!turningSet().contains(vehicle.getId())) {
                    vehicle.update(deltaTime, this);
                }
                continue;
            }

            // 🔥 ensure target exists
            if (vehicle.getCurrentTargetStop() == null) continue;

            // 🔥 compute path if missing or broken BEFORE vehicle movement
            if (vehicle.getPath() == null || vehicle.getPath().isEmpty()) {
                List<Tile> path = gameMap.findPath(
                        vehicle.getCurrentTile(),
                        vehicle.getCurrentTargetStop().getTile()
                );

                if (path != null) {
                    vehicle.setPath(path);
                }
            }

            // 🔥 NOW update vehicle logic with path ready
            if (!turningSet().contains(vehicle.getId())) {
                vehicle.update(deltaTime, this);
            }

            // 🔥 detect arrival safely (only if path exists)
            if (vehicle.getPath() == null || vehicle.getPath().isEmpty()) {
                continue;
            }

            boolean atEndOfPath =
                    vehicle.getPathIndex() >= vehicle.getPath().size() - 1 &&
                    vehicle.getMoveProgress() < 0.05f;

            if (atEndOfPath) {
                Stop nextStop = vehicle.getCurrentRoute()
                        .getNextStop(vehicle.getCurrentTargetStop());

                if (nextStop != null && nextStop != vehicle.getCurrentTargetStop()) {

                    List<Tile> newPath = gameMap.findPath(
                            vehicle.getCurrentTile(),
                            nextStop.getTile()
                    );

                    if (newPath != null && !newPath.isEmpty()) {
                        vehicle.setCurrentTargetStop(nextStop);
                        vehicle.setPath(newPath);
                    }
                }
            }
        }
    }

    // =========================
    // COLLISION SYSTEM
    // =========================
    public List<Vehicle> getVehiclesOnTile(Tile tile) {
        List<Vehicle> result = new ArrayList<>();

        for (Vehicle v : vehicles) {
            if (v.getCurrentTile() == null) continue;
            if (v.getCurrentTile() == tile) {
                result.add(v);
            }
        }

        return result;
    }

    public boolean canEnterTile(Vehicle vehicle, Tile tile, Direction direction) {

        List<Vehicle> occupants = getVehiclesOnTile(tile);

        List<Vehicle> others = new ArrayList<>();
        for (Vehicle v : occupants) {
            if (v != vehicle) others.add(v);
        }

        if (others.size() >= 2) return false;

        for (Vehicle v : others) {
            if (v.getTravelDirection() == direction) return false;
        }

        if (tile.hasTrafficLight()) {
            TrafficLight tl = tile.getTrafficLight();
            if (!tl.isGreen(direction)) return false;
        }

        return true;
    }
}