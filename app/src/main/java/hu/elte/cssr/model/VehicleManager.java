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
    private static final long serialVersionUID = 1L;

    private final List<Vehicle> vehicles;

    // Transient: runtime-only turning state, not persisted across save/load
    private transient Set<Integer> turningVehicles;
    // Transient: reassigned by GameController after load (captures JavaFX refs)
    private transient java.util.function.BiConsumer<String,Boolean> toastCallback;
    private transient float lastDelta = 0.016f;
    public float getLastDelta() { return lastDelta; }

    public void setToastCallback(java.util.function.BiConsumer<String,Boolean> cb) {
        this.toastCallback = cb;
        // Re-wire existing vehicles (needed after save/load)
        for (Vehicle v : vehicles) v.setToastCallback(cb);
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
            // Wire toast so vehicle can show maintenance messages
            vehicle.setToastCallback(toastCallback);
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
        this.lastDelta = deltaTime;

        for (Vehicle vehicle : vehicles) {

            // ── Garage-bound vehicle ──────────────────────────────────────────
            if (vehicle.getCurrentRoute() == null && vehicle.isReturningToGarage()) {
                Garage garage = vehicle.getHomeGarage();
                if (garage != null && vehicle.getCurrentTile() != null
                        && (vehicle.getPath() == null || vehicle.getPath().isEmpty())) {
                    int dx = Math.abs(vehicle.getCurrentTile().getX() - garage.getTile().getX());
                    int dy = Math.abs(vehicle.getCurrentTile().getY() - garage.getTile().getY());
                    if (dx + dy > 1) {
                        // Multiple vehicles: each finds its own path to adjacent road
                        Tile target = findAdjacentRoad(garage.getTile(), gameMap);
                        if (target != null) {
                            List<Tile> gp = gameMap.findPath(vehicle.getCurrentTile(), target);
                            if (gp != null) vehicle.setPath(gp);
                        }
                    }
                }
                if (!turningSet().contains(vehicle.getId())) vehicle.update(deltaTime, this);
                continue;
            }

            // ── Idle vehicle (no route, not going to garage) ──────────────────
            if (vehicle.getCurrentRoute() == null) {
                if (!turningSet().contains(vehicle.getId())) vehicle.update(deltaTime, this);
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

            if (!turningSet().contains(vehicle.getId())) {
                vehicle.update(deltaTime, this);
            }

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
            // Vehicles in maintenance don't block road traffic
            if (v != vehicle && !v.isReturningToGarage()) others.add(v);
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
    private Tile findAdjacentRoad(Tile tile, GameMap gameMap) {
        if (tile == null) return null;
        int x = tile.getX(), y = tile.getY();
        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        for (int[] d : dirs) {
            int nx = x + d[0], ny = y + d[1];
            if (!gameMap.inBounds(nx, ny)) continue;
            Tile adj = gameMap.getTile(nx, ny);
            TileType t = adj.getType();
            if (t == TileType.ROAD || t == TileType.STOP) return adj;
        }
        return null;
    }
}
