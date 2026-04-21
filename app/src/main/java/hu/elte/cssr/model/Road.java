package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.EnumMap;
import java.util.Map;

/**
 * A road segment wrapping a tile. Maintains a directed adjacency graph of connected roads
 * used by BFS pathfinding. A tile with 3+ connections is an intersection.
 */
public class Road implements java.io.Serializable {
    private final Tile tile;
    private final Map<Direction, Road> connections;
    private int speedLimit;

    public Road(Tile tile) {
        this.tile = tile;
        this.connections = new EnumMap<>(Direction.class);
        this.speedLimit = 1;
    }

    public void connect(Direction direction, Road road) {
        connections.put(direction, road);
    }

    public Road getConnection(Direction direction) {
        return connections.get(direction);
    }

    public Map<Direction, Road> getConnections() {
        return connections;
    }

    public boolean isIntersection() {
        return connections.size() >= 3;
    }

    public Tile getTile() {
        return tile;
    }

    public int getSpeedLimit() {
        return speedLimit;
    }

    public void setSpeedLimit(int speedLimit) {
        this.speedLimit = speedLimit;
    }
}
