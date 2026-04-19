package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;

public class VehicleManager implements java.io.Serializable {
    private final List<Vehicle> vehicles;

    private final java.util.Set<Integer> turningVehicles = new java.util.HashSet<>();
    private java.util.function.BiConsumer<String,Boolean> toastCallback;

    public void setToastCallback(java.util.function.BiConsumer<String,Boolean> cb) { this.toastCallback = cb; }
    private void toast(String msg, boolean income) { if (toastCallback != null) toastCallback.accept(msg, income); }

    public VehicleManager() {
        this.vehicles = new ArrayList<>();
    }

    public void setTurning(int vehicleId, boolean turning) {
        if (turning) turningVehicles.add(vehicleId);
        else         turningVehicles.remove(vehicleId);
    }

    public boolean isTurning(int vehicleId) {
        return turningVehicles.contains(vehicleId);
    }

    public void addVehicle(Vehicle vehicle) {
        vehicles.add(vehicle);
    }

    public void removeVehicle(Vehicle vehicle) {
        vehicles.remove(vehicle);
    }

    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    public void updateAll(float deltaTime, GameMap gameMap) {
        for (Vehicle vehicle : vehicles) {

            // ✅ FIX 1: ensure route is set (critical bug prevention)
            if (vehicle.getCurrentRoute() == null) continue;

            // Compute path if missing
            if (vehicle.getPath() == null && vehicle.getCurrentTargetStop() != null) {
                List<Tile> path = gameMap.findPath(
                        vehicle.getCurrentTile(),
                        vehicle.getCurrentTargetStop().getTile()
                );
                if (path != null) vehicle.setPath(path);
            }

            // Movement (respects time system)
            if (!turningVehicles.contains(vehicle.getId())) {
                vehicle.update(deltaTime, this);
            }

            // Safe path switching ONLY when fully settled
            boolean atEndOfPath = vehicle.getPath() != null
                    && vehicle.getPathIndex() >= vehicle.getPath().size() - 1
                    && vehicle.getMoveProgress() < 0.05f;

            if (atEndOfPath && vehicle.getCurrentTargetStop() != null) {
                Stop nextStop = vehicle.getCurrentRoute().getNextStop(vehicle.getCurrentTargetStop());

                if (nextStop != null && nextStop != vehicle.getCurrentTargetStop()) {
                    List<Tile> newPath = gameMap.findPath(
                            vehicle.getCurrentTile(),
                            nextStop.getTile()
                    );

                    if (newPath != null) {
                        vehicle.setCurrentTargetStop(nextStop);
                        vehicle.setPath(newPath);
                    }
                }
            }
        }
    }


    public List<Vehicle> getVehiclesOnTile(Tile tile) {
        List<Vehicle> result = new ArrayList<>();
        for (Vehicle v : vehicles) {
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
