package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class VehicleManager {
    private final List<Vehicle> vehicles;
    private final Map<Tile, Deque<Integer>> intersectionQueues;
    private GameMap currentMap;

    public VehicleManager() {
        this.vehicles = new ArrayList<>();
        this.intersectionQueues = new HashMap<>();
        this.currentMap = null;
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
        this.currentMap = gameMap;
        cleanupIntersectionQueues();

        for (Vehicle vehicle : vehicles) {
            if (vehicle.getCurrentRoute() != null && vehicle.getPath() == null
                    && vehicle.getCurrentTargetStop() != null) {
                List<Tile> path = gameMap.findPath(
                        vehicle.getCurrentTile(),
                        vehicle.getCurrentTargetStop().getTile()
                );
                if (path != null) {
                    vehicle.setPath(path);
                }
            }
            vehicle.update(deltaTime, this);

            if (vehicle.getCurrentRoute() != null && vehicle.getPath() != null
                    && vehicle.getPathIndex() >= vehicle.getPath().size() - 1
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

    public boolean canEnterTile(Vehicle vehicle, Tile tile, Direction direction) {
        List<Vehicle> occupants = getVehiclesOnTile(tile);

        for (Vehicle v : occupants) {
            if (v == vehicle) continue;

            if (v.getTravelDirection() == direction) {
                return false;
            }
        }

        if (!isIntersectionTile(tile)) {
            return true;
        }

        for (Vehicle v : occupants) {
            if (v != vehicle) {
                return false;
            }
        }

        Deque<Integer> queue = intersectionQueues.computeIfAbsent(tile, t -> new LinkedList<>());
        int id = vehicle.getId();
        if (!queue.contains(id)) {
            queue.addLast(id);
        }

        while (!queue.isEmpty() && !isVehicleIdActive(queue.peekFirst())) {
            queue.removeFirst();
        }

        if (queue.isEmpty() || queue.peekFirst() != id) {
            return false;
        }

        queue.removeFirst();
        if (queue.isEmpty()) {
            intersectionQueues.remove(tile);
        }

        return true;
    }

    private boolean isIntersectionTile(Tile tile) {
        if (currentMap == null || tile == null) {
            return false;
        }
        Road road = currentMap.getRoad(tile);
        return road != null && road.isIntersection();
    }

    private boolean isVehicleIdActive(int id) {
        for (Vehicle v : vehicles) {
            if (v.getId() == id) {
                return true;
            }
        }
        return false;
    }

    private void cleanupIntersectionQueues() {
        List<Tile> emptyTiles = new ArrayList<>();
        for (Map.Entry<Tile, Deque<Integer>> entry : intersectionQueues.entrySet()) {
            Deque<Integer> queue = entry.getValue();
            queue.removeIf(id -> !isVehicleIdActive(id));
            if (queue.isEmpty()) {
                emptyTiles.add(entry.getKey());
            }
        }
        for (Tile tile : emptyTiles) {
            intersectionQueues.remove(tile);
        }
    }
}
