package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.List;

public abstract class Vehicle {
    private static int nextId = 1;

    protected int id;
    protected float speed;
    protected int capacity;
    protected float maintenanceCost;
    protected int age;
    protected Tile currentTile;
    protected Route currentRoute;
    protected GoodsType acceptedGoods;
    protected int cargo;

    protected List<Tile> path;
    protected int pathIndex;
    protected float moveProgress;
    protected Stop currentTargetStop;
    protected Direction travelDirection;

    protected Vehicle(float speed, int capacity, float maintenanceCost, GoodsType acceptedGoods) {
        this.id = nextId++;
        this.speed = speed;
        this.capacity = capacity;
        this.maintenanceCost = maintenanceCost;
        this.acceptedGoods = acceptedGoods;
        this.cargo = 0;
        this.age = 0;
        this.pathIndex = 0;
        this.moveProgress = 0;
    }

    public void update(float delta, VehicleManager manager) {
        if (currentRoute == null || path == null || path.isEmpty()) return;

        moveProgress += speed * delta;

        while (moveProgress >= 1.0f && pathIndex < path.size() - 1) {
            Tile nextTile = path.get(pathIndex + 1);

            Direction dir = directionTo(currentTile, nextTile);
            if (dir != null && !manager.canEnterTile(this, nextTile, dir)) {
                // Clamp just below the tile boundary — vehicle waits here,
                // matching whatever speed the vehicle ahead allows.
                // Do NOT reset to 0 (that causes the bounce oscillation).
                moveProgress = 0.95f;
                return;
            }

            pathIndex++;
            currentTile = nextTile;
            travelDirection = dir;
            moveProgress -= 1.0f;

            if (pathIndex >= path.size() - 1) {
                handleStopArrival();
                break;
            }
        }

        // Never exceed 1.0 — keeps the vehicle within the current tile
        // so the renderer always has a well-defined from/to pair
        if (moveProgress > 1.0f) moveProgress = 1.0f;
    }

    private void handleStopArrival() {
        if (currentTargetStop != null) {
            unloadCargo(currentTargetStop);
            loadCargo(currentTargetStop);
        }
        advanceToNextStop();
    }

    private void advanceToNextStop() {
        if (currentRoute == null) return;
        Stop nextStop = currentRoute.getNextStop(currentTargetStop);
        if (nextStop == null || nextStop == currentTargetStop) return;
        currentTargetStop = nextStop;
        path = null;   // force VehicleManager to compute a new path
        pathIndex = 0;
        moveProgress = 0;
    }

    public void loadCargo(Stop stop) {
        int space = capacity - cargo;
        if (space <= 0) return;
        int loaded = stop.unloadGoods(acceptedGoods, space);
        cargo += loaded;
    }

    public void unloadCargo(Stop stop) {
        if (cargo <= 0) return;
        stop.loadGoods(acceptedGoods, cargo);
        cargo = 0;
    }

    public void setPath(List<Tile> path) {
        this.path = path;
        this.pathIndex = 0;
        this.moveProgress = 0;
    }

    public void setCurrentTargetStop(Stop stop) {
        this.currentTargetStop = stop;
    }

    public Stop getCurrentTargetStop() {
        return currentTargetStop;
    }

    private Direction directionTo(Tile from, Tile to) {
        int dx = to.getX() - from.getX();
        int dy = to.getY() - from.getY();
        if (dx == 1 && dy == 0) return Direction.EAST;
        if (dx == -1 && dy == 0) return Direction.WEST;
        if (dx == 0 && dy == 1) return Direction.SOUTH;
        if (dx == 0 && dy == -1) return Direction.NORTH;
        return null;
    }

    public int getId() { return id; }
    public float getSpeed() { return speed; }
    public int getCapacity() { return capacity; }
    public int getAge() { return age; }
    public float getMaintenanceCost() { return maintenanceCost; }
    public boolean needsMaintenance() { return age > 100; }
    public Tile getCurrentTile() { return currentTile; }
    public void setCurrentTile(Tile tile) { this.currentTile = tile; }
    public Route getCurrentRoute() { return currentRoute; }
    public void setCurrentRoute(Route route) { this.currentRoute = route; }
    public GoodsType getAcceptedGoods() { return acceptedGoods; }
    public int getCargo() { return cargo; }
    public Direction getTravelDirection() { return travelDirection; }
    public List<Tile> getPath() { return path; }
    public int getPathIndex() { return pathIndex; }
    public float getMoveProgress() { return moveProgress; }
    public abstract String getTypeName();
}
