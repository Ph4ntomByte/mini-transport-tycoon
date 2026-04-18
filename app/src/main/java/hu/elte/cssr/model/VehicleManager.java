package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.List;

public class VehicleManager {
    private final List<Vehicle> vehicles;

    // Vehicle IDs currently mid-turn — movement frozen until turn completes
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

            // Compute new path if we have a target but no path yet
            if (vehicle.getCurrentRoute() != null && vehicle.getPath() == null
                    && vehicle.getCurrentTargetStop() != null) {
                List<Tile> path = gameMap.findPath(
                        vehicle.getCurrentTile(),
                        vehicle.getCurrentTargetStop().getTile()
                );
                if (path != null) vehicle.setPath(path);
            }

            // Skip movement update while mid-turn (renderer controls this)
            if (!turningVehicles.contains(vehicle.getId())) {
                int cargoBefore = vehicle.getCargo();
                vehicle.update(deltaTime, this);
                int cargoAfter = vehicle.getCargo();
                if (cargoAfter > cargoBefore) {
                    String g = vehicle.getAcceptedGoods() != null ? vehicle.getAcceptedGoods().name() : "Goods";
                    toast(g + " loaded (" + cargoAfter + ")", false);
                } else if (cargoAfter < cargoBefore && cargoBefore > 0) {
                    String g = vehicle.getAcceptedGoods() != null ? vehicle.getAcceptedGoods().name() : "Goods";
                    toast(g + " delivered (" + cargoBefore + ")", true);
                }
            }

            // At end of path AND vehicle has fully settled on its tile (moveProgress < 0.05)
            // Only then switch to the next stop — this prevents mid-interpolation path switches
            // which caused the visual lane-snap / backwards-glide on turns
            boolean atEndOfPath = vehicle.getPath() != null
                    && vehicle.getPathIndex() >= vehicle.getPath().size() - 1
                    && vehicle.getMoveProgress() < 0.05f;

            if (vehicle.getCurrentRoute() != null && atEndOfPath
                    && vehicle.getCurrentTargetStop() != null) {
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

    /**
     * A tile has two lanes — one per axis direction.
     * EAST and WEST share a horizontal road but use opposite lanes.
     * SOUTH and NORTH share a vertical road but use opposite lanes.
     * Rules:
     *   1. Max 2 vehicles per tile total.
     *   2. Max 1 vehicle per lane (same direction = same lane).
     */
    public boolean canEnterTile(Vehicle vehicle, Tile tile, Direction direction) {
        List<Vehicle> occupants = getVehiclesOnTile(tile);
        // Remove self from count
        List<Vehicle> others = new ArrayList<>();
        for (Vehicle v : occupants) {
            if (v != vehicle) others.add(v);
        }

        // Rule 1 — max 2 vehicles total
        if (others.size() >= 2) return false;

        // Rule 2 — max 1 per lane (same direction means same lane)
        for (Vehicle v : others) {
            if (v.getTravelDirection() == direction) return false;
        }

        return true;
    }
}