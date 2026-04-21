package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Handles vehicle and route lifecycle operations including purchase, assignment,
 * goods transfers between stops and facilities, and per-tick maintenance cost deduction.
 */
class VehicleController {

    public static final int MINI_BUS_COST    = 15_000;
    public static final int COACH_BUS_COST   = 40_000;
    public static final int SMALL_TRUCK_COST = 12_000;
    public static final int LARGE_TRUCK_COST = 35_000;

    private final GameMap                    gameMap;
    private final Economy                    economy;
    private final VehicleManager             vehicleManager;
    private final Runnable                   hudRefresher;
    private final BiConsumer<String, Boolean> toaster;
    private final Runnable                   rightRefresher;

    VehicleController(GameMap gameMap, Economy economy, VehicleManager vehicleManager,
                      Runnable hudRefresher,
                      BiConsumer<String, Boolean> toaster,
                      Runnable rightRefresher) {
        this.gameMap        = gameMap;
        this.economy        = economy;
        this.vehicleManager = vehicleManager;
        this.hudRefresher   = hudRefresher;
        this.toaster        = toaster;
        this.rightRefresher = rightRefresher;
    }

    // ── Routes ────────────────────────────────────────────────────────────────

    /**
     * Creates a circular route from the given ordered list of stops if all consecutive
     * stop pairs are reachable by road.
     * @param stops ordered stops; must contain at least 2 entries
     * @return the new {@link Route}, or {@code null} if a path is missing
     */
    Route createRoute(List<Stop> stops) {
        Route route = gameMap.createRoute(stops);
        if (route != null) rightRefresher.run();
        return route;
    }

    /**
     * Removes the route and its assigned vehicle (if any) from the simulation.
     * @param route the route to delete
     */
    void deleteRoute(Route route) {
        if (route.getAssignedVehicle() != null) vehicleManager.removeVehicle(route.getAssignedVehicle());
        gameMap.removeRoute(route);
        rightRefresher.run();
    }

    // ── Vehicles ──────────────────────────────────────────────────────────────

    /** Returns {@code true} if at least one garage has been built on the map. */
    boolean hasGarage() {
        return !gameMap.getGarages().isEmpty();
    }

    /**
     * Purchases a vehicle of the given type, deducts its cost, and parks it in the garage.
     * @param garage      target garage; must not be full
     * @param vehicleType one of "MiniBus", "CoachBus", "SmallTruck", "LargeTruck"
     * @param goodsType   cargo type for trucks; ignored for buses
     * @return the new vehicle, or {@code null} if insufficient funds or capacity
     */
    Vehicle buyVehicleForGarage(Garage garage, String vehicleType, GoodsType goodsType) {
        if (garage == null) return null;
        int cost = getVehicleCost(vehicleType);
        if (economy.getCapital() < cost) return null;
        Vehicle v = createVehicleInstance(vehicleType, goodsType);
        if (v == null) return null;
        economy.deductCost(cost);
        v.setCurrentTile(garage.getTile());
        garage.addVehicle(v);
        vehicleManager.addVehicle(v);
        toaster.accept("-$" + String.format("%,d", cost) + "  " + vehicleType, false);
        rightRefresher.run();
        hudRefresher.run();
        return v;
    }

    /**
     * Assigns an unrouted vehicle to the given route and configures its delivery callback.
     * @return {@code true} if assignment succeeded; fails if the route already has a vehicle
     */
    boolean assignVehicleToRoute(Vehicle vehicle, Route route) {
        if (vehicle == null || route == null) return false;
        if (route.getStops().size() < 2) return false;
        if (route.getAssignedVehicle() != null) return false;
        if (vehicle.getCurrentRoute() != null) vehicle.getCurrentRoute().assignVehicle(null);

        Stop first = route.getStops().get(0);
        vehicle.setCurrentRoute(route);
        vehicle.setCurrentTargetStop(first);
        vehicle.setOnDeliveryCallback((g, amount) -> {
            if (g == GoodsType.PASSENGERS && vehicle.getCurrentTargetStop() != null
                    && isAdjacentToCity(vehicle.getCurrentTargetStop())) {
                int income = amount * 200;
                economy.addIncome(income);
                toaster.accept(amount + " passengers arrived  +$" + String.format("%,d", income), true);
                hudRefresher.run();
            }
        });
        route.assignVehicle(vehicle);
        rightRefresher.run();
        return true;
    }

    /**
     * Convenience method: buys a vehicle from the first available garage and assigns it to the route.
     * @return {@code true} if both purchase and assignment succeeded
     */
    boolean buyAndAssignVehicle(Route route, String vehicleType, GoodsType goodsType) {
        if (route == null || gameMap.getGarages().isEmpty()) return false;
        Garage garage = gameMap.getGarages().get(0);
        Vehicle vehicle = buyVehicleForGarage(garage, vehicleType, goodsType);
        if (vehicle == null) return false;
        return assignVehicleToRoute(vehicle, route);
    }

    /**
     * Detaches and destroys the vehicle currently assigned to the given route.
     * @param route the route whose vehicle should be removed
     */
    void removeVehicleFromRoute(Route route) {
        if (route == null) return;
        Vehicle v = route.getAssignedVehicle();
        if (v != null) {
            vehicleManager.removeVehicle(v);
            rightRefresher.run();
        }
        hudRefresher.run();
    }

    /**
     * Sells the vehicle for 50 % of its purchase price and removes it from the simulation.
     * @return {@code true} if the vehicle was sold
     */
    boolean sellVehicle(Vehicle vehicle) {
        if (vehicle == null) return false;
        vehicleManager.removeVehicle(vehicle);
        int baseCost = switch (vehicle.getTypeName()) {
            case "MiniBus"    -> MINI_BUS_COST;
            case "CoachBus"   -> COACH_BUS_COST;
            case "SmallTruck" -> SMALL_TRUCK_COST;
            case "LargeTruck" -> LARGE_TRUCK_COST;
            default           -> 0;
        };
        int refund = (int) (baseCost * 0.5f);
        economy.addIncome(refund);
        toaster.accept("+$" + String.format("%,d", refund) + " Vehicle Sold", true);
        rightRefresher.run();
        hudRefresher.run();
        return true;
    }

    // ── Simulation helpers ────────────────────────────────────────────────────

    /**
     * Transfers goods between stops, adjacent facilities, and adjacent cities each simulation tick,
     * accumulating earned income in {@code pendingIncomeRef[0]}.
     * @param pendingIncomeRef single-element array used as an in-out income accumulator
     */
    void processGoodsTransfers(int pendingIncomeRef[]) {
        int income = 0;
        for (Stop stop : gameMap.getStops()) {
            Tile t = stop.getTile();
            int x = t.getX(), y = t.getY();
            int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
            for (int[] d : dirs) {
                int nx = x + d[0], ny = y + d[1];
                if (!gameMap.inBounds(nx, ny)) continue;
                Tile nb = gameMap.getTile(nx, ny);
                if (nb.getType() == TileType.FACILITY) {
                    IndustrialFacility fac = getFacilityAt(nx, ny);
                    if (fac == null) continue;
                    if (fac.getConsumes().isEmpty() && fac.getStock() > 0 && stopHasActiveVehicle(stop)) {
                        int taken = fac.takeStock(Math.min(fac.getStock(), 5));
                        stop.loadGoods(fac.getProduces(), taken);
                    }
                    if (!fac.getConsumes().isEmpty()) {
                        for (GoodsType g : fac.getConsumes()) {
                            int waiting = stop.getWaitingGoods(g);
                            if (waiting > 0) { int take = Math.min(waiting, 5); stop.unloadGoods(g, take); fac.deliverInput(g, take); }
                        }
                        if (fac.getStock() > 0 && stopHasActiveVehicle(stop)) {
                            int taken = fac.takeStock(Math.min(fac.getStock(), 5));
                            stop.loadGoods(fac.getProduces(), taken);
                        }
                    }
                }
                if (nb.getType() == TileType.CITY) {
                    City city = getCityAt(nx, ny);
                    if (city == null) continue;
                    int passDemand = city.getDemand(GoodsType.PASSENGERS);
                    if (passDemand > 0 && stop.getWaitingGoods(GoodsType.PASSENGERS) < 20)
                        stop.loadGoods(GoodsType.PASSENGERS, 1);
                    for (GoodsType g : GoodsType.values()) {
                        if (g == GoodsType.PASSENGERS) continue;
                        int waiting = stop.getWaitingGoods(g);
                        if (waiting <= 0 || city.getDemand(g) <= 0) continue;
                        int deliver = Math.min(waiting, 10);
                        stop.unloadGoods(g, deliver);
                        city.receiveDelivery(g, deliver);
                        int earned = deliver * 500;
                        economy.addIncome(earned);
                        income += earned;
                    }
                }
            }
        }
        pendingIncomeRef[0] += income;
    }

    /**
     * Deducts per-vehicle maintenance costs proportional to the elapsed real time {@code dt}.
     * @param dt real seconds elapsed since the last tick
     */
    void deductMaintenanceCosts(float dt) {
        for (Vehicle v : vehicleManager.getVehicles()) {
            economy.deductCost(v.getMaintenanceCost() * dt / 60f);
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private boolean stopHasActiveVehicle(Stop stop) {
        for (Route r : gameMap.getRoutes())
            if (r.getAssignedVehicle() != null && r.getStops().contains(stop)) return true;
        return false;
    }

    /**
     * Returns {@code true} if any of the four neighbours of the stop's tile is a city tile.
     * Used to decide whether passenger delivery earns income.
     */
    boolean isAdjacentToCity(Stop stop) {
        int x = stop.getTile().getX(), y = stop.getTile().getY();
        for (int[] d : new int[][]{{0,1},{0,-1},{1,0},{-1,0}}) {
            if (!gameMap.inBounds(x+d[0], y+d[1])) continue;
            if (gameMap.getTile(x+d[0], y+d[1]).getType() == TileType.CITY) return true;
        }
        return false;
    }

    private IndustrialFacility getFacilityAt(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        for (IndustrialFacility f : gameMap.getFacilities())
            if (f.getOccupiedTiles().contains(tile)) return f;
        return null;
    }

    private City getCityAt(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        for (City c : gameMap.getCities())
            if (c.getOccupiedTiles().contains(tile)) return c;
        return null;
    }

    private int getVehicleCost(String vehicleType) {
        return switch (vehicleType) {
            case "MiniBus"    -> MINI_BUS_COST;
            case "CoachBus"   -> COACH_BUS_COST;
            case "SmallTruck" -> SMALL_TRUCK_COST;
            case "LargeTruck" -> LARGE_TRUCK_COST;
            default           -> Integer.MAX_VALUE;
        };
    }

    private Vehicle createVehicleInstance(String vehicleType, GoodsType goodsType) {
        return switch (vehicleType) {
            case "MiniBus"    -> new MiniBus();
            case "CoachBus"   -> new CoachBus();
            case "SmallTruck" -> new SmallTruck(goodsType != null ? goodsType : GoodsType.IRON_ORE);
            case "LargeTruck" -> new LargeTruck(goodsType != null ? goodsType : GoodsType.IRON_ORE);
            default           -> null;
        };
    }
}
