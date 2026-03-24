package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.List;

public class VehicleManager {
    private final List<Vehicle> vehicles;

    public VehicleManager() {
        this.vehicles = new ArrayList<>();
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

        return true;
    }
}
