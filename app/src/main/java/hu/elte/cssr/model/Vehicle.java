package hu.elte.cssr.model;

import java.io.Serializable;
import java.util.List;

/**
 * Abstract base for all vehicle types. Manages tile-by-tile movement along a path,
 * cargo load/unload, route following, and periodic return-to-garage for maintenance.
 * Subclasses define speed, capacity, maintenance cost, and accepted goods type.
 */
public abstract class Vehicle implements Serializable {
    private static final long serialVersionUID = 1L;

    private static int nextId = 1;

    protected int id;
    protected float speed;
    protected int capacity;
    protected float maintenanceCost;

    protected float age;

    protected Tile currentTile;
    protected Route currentRoute;
    protected GoodsType acceptedGoods;
    protected int cargo;

    protected List<Tile> path;
    protected int pathIndex;
    protected float moveProgress;
    protected Stop currentTargetStop;
    protected Direction travelDirection;

    // Not serialized — reassigned by GameController.assignVehicleToRoute after load
    private transient java.util.function.BiConsumer<GoodsType,Integer> onDeliveryCallback;
    private transient java.util.function.BiConsumer<String,Boolean> toastCallback;
    public void setToastCallback(java.util.function.BiConsumer<String,Boolean> cb) { this.toastCallback = cb; }
    private void toast(String msg, boolean income) { if (toastCallback != null) toastCallback.accept(msg, income); }

    // ── Garage / lifecycle ─────────────────────────
    protected Garage homeGarage;
    protected boolean returningToGarage = false;
    protected float maintenanceTimer = 0f;

    // 🔥 NEW: remember route before maintenance
    private Route lastRouteBeforeMaintenance;

    public void setOnDeliveryCallback(java.util.function.BiConsumer<GoodsType,Integer> cb) {
        this.onDeliveryCallback = cb;
    }

    protected Vehicle(float speed, int capacity, float maintenanceCost, GoodsType acceptedGoods) {
        this.id = nextId++;
        this.speed = speed;
        this.capacity = capacity;
        this.maintenanceCost = maintenanceCost;
        this.acceptedGoods = acceptedGoods;

        this.cargo = 0;
        this.age = 0f;

        this.pathIndex = 0;
        this.moveProgress = 0;
    }

    public void update(float delta, VehicleManager manager) {

        age += delta;

        // 🔥 maintenance mode
        if (returningToGarage) {
            handleReturnToGarage(manager);
            return;
        }

        if (currentRoute == null || path == null || path.isEmpty()) return;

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

        // trigger maintenance
        if (needsMaintenance() && homeGarage != null) {
            returningToGarage = true;
            lastRouteBeforeMaintenance = currentRoute;
            if (currentRoute != null) currentRoute.clearAssignedVehicle();
            currentRoute = null;
            resetPath();
            toast(getTypeName() + " heading to garage for maintenance…", false);
        }
    }

    // ── RETURN TO GARAGE ─────────────────────────

    private void handleReturnToGarage(VehicleManager manager) {
        if (homeGarage == null) { returningToGarage = false; return; }

        Tile garageTile = homeGarage.getTile();
        boolean atGarage = currentTile != null &&
            Math.abs(currentTile.getX() - garageTile.getX()) +
            Math.abs(currentTile.getY() - garageTile.getY()) <= 1;

        // ── Counting down at garage ───────────────────────────────────────────
        if (atGarage && maintenanceTimer > 0) {
            maintenanceTimer -= manager.getLastDelta();
            return;
        }

        // ── Maintenance complete ──────────────────────────────────────────────
        if (atGarage && maintenanceTimer <= 0 && returningToGarage) {
            age = 0;
            maintenanceTimer = 0;
            returningToGarage = false;
            toast(getTypeName() + " maintenance done — back on route ✓", true);
            if (lastRouteBeforeMaintenance != null) {
                Route restored = lastRouteBeforeMaintenance;
                lastRouteBeforeMaintenance = null;
                restored.assignVehicle(this);   // re-wires both sides
                if (!restored.getStops().isEmpty())
                    currentTargetStop = restored.getStops().get(0);
            }
            resetPath();
            return;
        }

        // ── Travelling to garage ──────────────────────────────────────────────
        if (path == null || path.isEmpty()) return;
        moveAlongPath(manager);

        // Arrived — start maintenance timer
        boolean nowAtGarage = currentTile != null &&
            Math.abs(currentTile.getX() - garageTile.getX()) +
            Math.abs(currentTile.getY() - garageTile.getY()) <= 1;
        if (nowAtGarage && maintenanceTimer == 0f) {
            maintenanceTimer = 10f;
            resetPath();
            toast(getTypeName() + " in maintenance (10s)…", false);
        }
    }

        // ── MOVEMENT ─────────────────────────

    private void moveAlongPath(VehicleManager manager) {
        moveProgress += Math.min(speed * manager.getLastDelta(), 1.0f);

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
        }
    }

    // ── STOP LOGIC ─────────────────────────

    private void handleStopArrival() {
        if (currentTargetStop != null) {
            boolean hadCargo = cargo > 0;

            unloadCargo(currentTargetStop);

            boolean deliveryOnly = !currentTargetStop.isLoadingAllowed();

            if (!(hadCargo && deliveryOnly)) {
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
        resetPath();
    }

    // ── CARGO ─────────────────────────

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

        if (onDeliveryCallback != null) {
            onDeliveryCallback.accept(acceptedGoods, amount);
        }

        return amount;
    }

    // ── HELPERS ─────────────────────────

    private void resetPath() {
        path = null;
        pathIndex = 0;
        moveProgress = 0;
    }

    public void setPath(List<Tile> path) {
        this.path = path;
        this.pathIndex = 0;
        this.moveProgress = 0;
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

    // ── Garage ─────────────────────────

    public void setHomeGarage(Garage garage) {
        this.homeGarage = garage;
    }

    public Garage getHomeGarage() {
        return homeGarage;
    }

    public boolean isReturningToGarage() {
        return returningToGarage;
    }

    // ── Getters ─────────────────────────

    public int getId() { return id; }
    public float getSpeed() { return speed; }
    public int getCapacity() { return capacity; }
    public float getAge() { return age; }
    public float getMaintenanceCost() { return maintenanceCost; }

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

    public void setCurrentTargetStop(Stop stop) {
        this.currentTargetStop = stop;
    }

    public Stop getCurrentTargetStop() {
        return currentTargetStop;
    }

    public abstract String getTypeName();
}