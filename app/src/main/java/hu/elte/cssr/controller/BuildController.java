package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;

import java.util.function.BiConsumer;

/**
 * Handles all player-initiated construction and demolition actions, enforcing cost
 * rules and delegating map mutations to {@link hu.elte.cssr.model.GameMap}.
 */
class BuildController {

    static final int ROAD_BUILD_COST        =  5_000;
    static final int ROAD_FOREST_EXTRA_COST =  3_000;
    static final int ROAD_DEMOLISH_REFUND   =  2_500;
    static final int STOP_BUILD_COST        = 10_000;
    static final int STOP_DEMOLISH_REFUND   =  5_000;
    static final int GARAGE_BUILD_COST      = 25_000;
    static final int GARAGE_DEMOLISH_REFUND = 12_500;
    static final int TRAFFIC_LIGHT_COST     =  8_000;
    static final int TRAFFIC_LIGHT_REFUND   =  4_000;

    private final GameMap                  gameMap;
    private final Economy                  economy;
    private final Runnable                 hudRefresher;
    private final BiConsumer<String, Boolean> toaster;
    private final Runnable                 rightRefresher;

    BuildController(GameMap gameMap, Economy economy,
                    Runnable hudRefresher,
                    BiConsumer<String, Boolean> toaster,
                    Runnable rightRefresher) {
        this.gameMap        = gameMap;
        this.economy        = economy;
        this.hudRefresher   = hudRefresher;
        this.toaster        = toaster;
        this.rightRefresher = rightRefresher;
    }

    /**
     * Attempts to build a road at the given tile, deducting cost (plus forest surcharge if applicable).
     * @return {@code true} if the road was placed successfully
     */
    boolean buildRoad(int x, int y) {
        if (!gameMap.canBuildRoad(x, y)) return false;
        Tile t = gameMap.getTile(x, y);
        int cost = ROAD_BUILD_COST + (t != null && t.getType() == TileType.FOREST ? ROAD_FOREST_EXTRA_COST : 0);
        if (economy.getCapital() < cost) return false;
        if (gameMap.buildRoad(x, y)) {
            economy.deductCost(cost);
            hudRefresher.run();
            toaster.accept("-$" + String.format("%,d", cost), false);
            return true;
        }
        return false;
    }

    /**
     * Demolishes a road tile and grants a partial refund.
     * @return {@code true} if demolition succeeded
     */
    boolean demolishRoad(int x, int y) {
        if (!gameMap.canDemolishRoad(x, y)) return false;
        if (gameMap.demolishRoad(x, y)) {
            economy.addIncome(ROAD_DEMOLISH_REFUND);
            hudRefresher.run();
            toaster.accept("+$" + String.format("%,d", ROAD_DEMOLISH_REFUND), true);
            return true;
        }
        return false;
    }

    /**
     * Places a bus/truck stop on a road tile adjacent to a city or facility.
     * @return {@code true} if the stop was placed successfully
     */
    boolean placeStop(int x, int y) {
        if (!gameMap.canPlaceStop(x, y)) return false;
        if (economy.getCapital() < STOP_BUILD_COST) return false;
        if (gameMap.placeStop(x, y)) {
            economy.deductCost(STOP_BUILD_COST);
            hudRefresher.run();
            toaster.accept("-$" + String.format("%,d", STOP_BUILD_COST), false);
            rightRefresher.run();
            return true;
        }
        return false;
    }

    /**
     * Removes an existing stop and grants a refund.
     * @return {@code true} if the stop was removed
     */
    boolean removeStop(int x, int y) {
        if (!gameMap.removeStop(x, y)) return false;
        economy.addIncome(STOP_DEMOLISH_REFUND);
        hudRefresher.run();
        toaster.accept("+$" + String.format("%,d", STOP_DEMOLISH_REFUND), true);
        rightRefresher.run();
        return true;
    }

    /**
     * Builds a bridge of the given type over a water tile if the player can afford it.
     * @param type the bridge material, which determines cost and speed limit
     * @return {@code true} if the bridge was placed
     */
    boolean buildBridge(int x, int y, BridgeType type) {
        if (economy.getCapital() < type.cost) return false;
        if (gameMap.buildBridge(x, y, type)) {
            economy.deductCost(type.cost);
            hudRefresher.run();
            toaster.accept("-$" + String.format("%,d", type.cost) + " " + type.displayName, false);
            return true;
        }
        return false;
    }

    /**
     * Returns {@code true} if the player has enough capital and the map allows a bridge here.
     */
    boolean canBuildBridge(int x, int y, BridgeType type) {
        return economy.getCapital() >= type.cost && gameMap.canBuildBridge(x, y, type);
    }

    /**
     * Builds a garage on an empty tile adjacent to a road.
     * @return {@code true} if the garage was placed
     */
    boolean buildGarage(int x, int y) {
        if (!gameMap.canPlaceGarage(x, y)) return false;
        if (economy.getCapital() < GARAGE_BUILD_COST) return false;
        if (gameMap.placeGarage(x, y)) {
            economy.deductCost(GARAGE_BUILD_COST);
            hudRefresher.run();
            rightRefresher.run();
            return true;
        }
        return false;
    }

    /** Returns {@code true} if funds are sufficient and the tile is a valid garage location. */
    boolean canBuildGarage(int x, int y) {
        return economy.getCapital() >= GARAGE_BUILD_COST && gameMap.canPlaceGarage(x, y);
    }

    /**
     * Removes an existing garage and grants a partial refund.
     * @return {@code true} if the garage was removed
     */
    boolean removeGarage(int x, int y) {
        if (!gameMap.removeGarage(x, y)) return false;
        economy.addIncome(GARAGE_DEMOLISH_REFUND);
        hudRefresher.run();
        toaster.accept("+$" + String.format("%,d", GARAGE_DEMOLISH_REFUND), true);
        rightRefresher.run();
        return true;
    }

    /**
     * Places a traffic light on a 3- or 4-way road intersection.
     * @return {@code true} if placement succeeded
     */
    boolean placeTrafficLight(int x, int y) {
        if (!gameMap.canPlaceTrafficLight(x, y)) return false;
        if (economy.getCapital() < TRAFFIC_LIGHT_COST) return false;
        if (gameMap.placeTrafficLight(x, y)) {
            economy.deductCost(TRAFFIC_LIGHT_COST);
            hudRefresher.run();
            toaster.accept("-$" + String.format("%,d", TRAFFIC_LIGHT_COST) + " Traffic Light", false);
            return true;
        }
        return false;
    }

    /**
     * Removes a traffic light from the given tile and grants a refund.
     * @return {@code true} if there was a light to remove
     */
    boolean removeTrafficLight(int x, int y) {
        if (!gameMap.removeTrafficLight(x, y)) return false;
        economy.addIncome(TRAFFIC_LIGHT_REFUND);
        hudRefresher.run();
        toaster.accept("+$" + String.format("%,d", TRAFFIC_LIGHT_REFUND), true);
        return true;
    }

    /** Returns {@code true} when funds and map rules both allow road construction here. */
    boolean canBuildRoad(int x, int y)      { return economy.getCapital() >= ROAD_BUILD_COST && gameMap.canBuildRoad(x, y); }
    /** Returns {@code true} if the tile contains a road with no stop on it. */
    boolean canDemolishRoad(int x, int y)   { return gameMap.canDemolishRoad(x, y); }
    /** Returns {@code true} when funds and map rules both allow stop placement here. */
    boolean canPlaceStop(int x, int y)      { return economy.getCapital() >= STOP_BUILD_COST && gameMap.canPlaceStop(x, y); }
    /** Returns {@code true} when funds and map rules both allow traffic light placement here. */
    boolean canPlaceTrafficLight(int x, int y) { return economy.getCapital() >= TRAFFIC_LIGHT_COST && gameMap.canPlaceTrafficLight(x, y); }

    /** Returns {@code true} if the tile is a road with a stop that can be removed. */
    boolean canRemoveStop(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.getType() == TileType.ROAD && tile.hasStop();
    }

    /** Returns {@code true} if the tile has a traffic light that can be removed. */
    boolean canRemoveTrafficLight(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.hasTrafficLight();
    }
}
