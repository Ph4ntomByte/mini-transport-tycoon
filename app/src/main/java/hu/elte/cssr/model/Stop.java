package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A bus/truck stop placed on a road tile adjacent to a city or facility.
 * Tracks waiting goods per type. When {@code loadingAllowed} is false the stop
 * is delivery-only (next to a consuming facility — vehicles drop off but do not pick up).
 */
public class Stop implements java.io.Serializable {
    private final Tile tile;
    private final List<Route> routes;
    private final Map<GoodsType, Integer> waitingGoods;
    private int waitingPassengers;
    private boolean loadingAllowed = true; // false = delivery-only stop (e.g. next to consuming facility)

    public Stop(Tile tile) {
        this.tile = tile;
        this.routes = new ArrayList<>();
        this.waitingGoods = new EnumMap<>(GoodsType.class);
        this.waitingPassengers = 0;
    }

    public Tile getTile() {
        return tile;
    }

    public void addRoute(Route route) {
        if (!routes.contains(route)) {
            routes.add(route);
        }
    }

    public void removeRoute(Route route) {
        routes.remove(route);
    }

    public List<Route> getRoutes() {
        return routes;
    }

    public void loadGoods(GoodsType type, int amount) {
        if (type == GoodsType.PASSENGERS) {
            waitingPassengers += amount;
        } else {
            waitingGoods.merge(type, amount, Integer::sum);
        }
    }

    public int unloadGoods(GoodsType type, int amount) {
        if (type == GoodsType.PASSENGERS) {
            int taken = Math.min(amount, waitingPassengers);
            waitingPassengers -= taken;
            return taken;
        }
        int available = waitingGoods.getOrDefault(type, 0);
        int taken = Math.min(amount, available);
        if (taken > 0) {
            waitingGoods.put(type, available - taken);
        }
        return taken;
    }

    public int getWaitingGoods(GoodsType type) {
        if (type == GoodsType.PASSENGERS) {
            return waitingPassengers;
        }
        return waitingGoods.getOrDefault(type, 0);
    }

    public int getWaitingPassengers() {
        return waitingPassengers;
    }
    public boolean isLoadingAllowed() { return loadingAllowed; }
    public void setLoadingAllowed(boolean allowed) { this.loadingAllowed = allowed; }
}
