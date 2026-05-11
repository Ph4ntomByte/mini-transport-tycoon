package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;

/**
 * An ordered circular list of stops visited by a single assigned vehicle.
 * {@link #getNextStop(Stop)} wraps around so vehicles loop indefinitely.
 */
public class Route implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final List<Stop> stops;
    private Vehicle assignedVehicle;

    public Route() {
        this.stops = new ArrayList<>();
    }

    public void addStop(Stop stop) {
        stops.add(stop);
        stop.addRoute(this);
    }

    public void removeStop(Stop stop) {
        stops.remove(stop);
        stop.removeRoute(this);
    }

    public List<Stop> getStops() {
        return stops;
    }

    public Stop getNextStop(Stop current) {
        if (stops.isEmpty()) return null;
        int index = stops.indexOf(current);
        if (index < 0) return stops.get(0);
        return stops.get((index + 1) % stops.size());
    }

    public Vehicle getAssignedVehicle() {
        return assignedVehicle;
    }

    /** Clears the slot without triggering callbacks — used during maintenance. */
    public void clearAssignedVehicle() { this.assignedVehicle = null; }

    public void assignVehicle(Vehicle vehicle) {

    // detach old vehicle safely
    if (this.assignedVehicle != null) {
        this.assignedVehicle.setCurrentRoute(null);
    }

    this.assignedVehicle = vehicle;

    if (vehicle != null) {
        vehicle.setCurrentRoute(this);
    }
    }
}