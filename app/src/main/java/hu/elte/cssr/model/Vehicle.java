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
    private java.util.function.BiConsumer<GoodsType,Integer> onDeliveryCallback;

    public void setOnDeliveryCallback(java.util.function.BiConsumer<GoodsType,Integer> cb) { this.onDeliveryCallback = cb; }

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

        // ✅ FIX 1: age must scale with time
        age += delta;

        // ✅ movement (already correct)
        moveProgress += speed * delta;

        while (moveProgress >= 1.0f && pathIndex < path.size() - 1) {
            Tile nextTile = path.get(pathIndex + 1);

            Direction dir = directionTo(currentTile, nextTile);
            if (dir != null && !manager.canEnterTile(this, nextTile, dir)) {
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
        if (moveProgress > 1.0f) moveProgress = 1.0f;
    }

    private void handleStopArrival() {
        if (currentTargetStop != null) {
            boolean hadCargo = cargo > 0;
            unloadCargo(currentTargetStop);
            // If we just delivered goods and this is a delivery-only stop, don't reload
            // This prevents a truck from picking up its own delivery before it reaches the facility
            boolean isDeliveryOnly = !currentTargetStop.isLoadingAllowed();
            if (!(hadCargo && isDeliveryOnly)) {
                loadCargo(currentTargetStop);
            }
        }
        advanceToNextStop();
    }

    private void advanceToNextStop() {
        if (currentRoute == null) return;
        Stop nextStop = currentRoute.getNextStop(currentTargetStop);
        if (nextStop == null || nextStop == currentTargetStop) return;

        currentTargetStop = nextStop;
        path = null;
        pathIndex = 0;
        moveProgress = 0;
    }

    public void loadCargo(Stop stop) {
        int space = capacity - cargo;
        if (space <= 0) return;
        int loaded = stop.unloadGoods(acceptedGoods, space);
        cargo += loaded;
    }

    public int unloadCargo(Stop stop) {
        if (cargo <= 0) return 0;
        int amount = cargo;
        stop.loadGoods(acceptedGoods, cargo);
        cargo = 0;
        if (onDeliveryCallback != null) onDeliveryCallback.accept(acceptedGoods, amount);
        return amount;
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

    // ✅ FIX 2: maintenance must scale properly
    public boolean needsMaintenance() {
        return age >= 100f;
    }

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