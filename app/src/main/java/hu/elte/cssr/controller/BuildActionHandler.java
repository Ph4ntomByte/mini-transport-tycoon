package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;

/**
 * Pure business-logic handler for all map build and demolish actions.
 * Applies costs to {@link Economy} and delegates placement validation to {@link GameMap}.
 * Has no JavaFX dependencies and can be unit-tested without a UI.
 */
public class BuildActionHandler {

    // ── Build costs ──────────────────────────────────────────────────────────
    public static final int ROAD_BUILD_COST        =  5_000;
    public static final int ROAD_FOREST_EXTRA_COST =  3_000;
    public static final int ROAD_DEMOLISH_REFUND   =  2_500;
    public static final int STOP_BUILD_COST        = 10_000;
    public static final int STOP_DEMOLISH_REFUND   =  5_000;
    public static final int GARAGE_BUILD_COST      = 25_000;
    public static final int TRAFFIC_LIGHT_COST     =  8_000;
    public static final int TRAFFIC_LIGHT_REFUND   =  4_000;

    /**
     * Result of a build action: success flag, user-facing message, and income flag.
     * When {@code success} is false, the message explains why.
     */
    public record BuildResult(boolean success, String message, boolean isIncome) {

        /** Successful action result. */
        public static BuildResult ok(String message, boolean isIncome) {
            return new BuildResult(true, message, isIncome);
        }

        /** Failed action result with a reason shown to the player. */
        public static BuildResult fail(String reason) {
            return new BuildResult(false, reason, false);
        }
    }

    private final GameMap gameMap;
    private final Economy economy;

    /**
     * @param gameMap the current map (not null)
     * @param economy the economy to deduct/refund costs (not null)
     */
    public BuildActionHandler(GameMap gameMap, Economy economy) {
        this.gameMap = gameMap;
        this.economy = economy;
    }

    // ── Road ─────────────────────────────────────────────────────────────────

    /**
     * Builds a road at (x, y). Forest tiles cost an extra {@link #ROAD_FOREST_EXTRA_COST}.
     *
     * @return success with cost message, or failure with reason
     */
    public BuildResult buildRoad(int x, int y) {
        if (!gameMap.canBuildRoad(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null) return BuildResult.fail("Out of bounds.");
            TileType type = t.getType();
            if (type == TileType.WATER)  return BuildResult.fail("Cannot build road on water.");
            if (type == TileType.CITY)   return BuildResult.fail("Cannot build road on city tile.");
            if (type == TileType.ROAD)   return BuildResult.fail("Road already exists here.");
            return BuildResult.fail("Cannot build road here.");
        }

        Tile t = gameMap.getTile(x, y);
        int cost = ROAD_BUILD_COST
                + (t != null && t.getType() == TileType.FOREST ? ROAD_FOREST_EXTRA_COST : 0);

        if (economy.getCapital() < cost)
            return BuildResult.fail("Not enough funds — need $" + String.format("%,d", cost) + ".");

        gameMap.buildRoad(x, y);
        economy.deductCost(cost);
        return BuildResult.ok("-$" + String.format("%,d", cost), false);
    }

    /**
     * Demolishes the road at (x, y) and refunds {@link #ROAD_DEMOLISH_REFUND}.
     *
     * @return success with refund message, or failure with reason
     */
    public BuildResult demolishRoad(int x, int y) {
        if (!gameMap.canDemolishRoad(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t != null && t.hasStop())
                return BuildResult.fail("Remove the stop before demolishing this road.");
            if (t == null || t.getType() != TileType.ROAD)
                return BuildResult.fail("No road to demolish here.");
            return BuildResult.fail("Cannot demolish road here.");
        }
        gameMap.demolishRoad(x, y);
        economy.addIncome(ROAD_DEMOLISH_REFUND);
        return BuildResult.ok("+$" + String.format("%,d", ROAD_DEMOLISH_REFUND), true);
    }

    // ── Stops ─────────────────────────────────────────────────────────────────

    /**
     * Places a stop at (x, y). The tile must be a road tile adjacent to a city or facility.
     *
     * @return success with cost message, or failure with reason
     */
    public BuildResult placeStop(int x, int y) {
        if (!gameMap.canPlaceStop(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null || t.getType() != TileType.ROAD)
                return BuildResult.fail("Stop must be placed on a road tile.");
            if (t.hasStop())
                return BuildResult.fail("A stop already exists here.");
            return BuildResult.fail("Stop must be adjacent to a city or facility.");
        }
        if (economy.getCapital() < STOP_BUILD_COST)
            return BuildResult.fail("Not enough funds — need $" + String.format("%,d", STOP_BUILD_COST) + ".");

        if (!gameMap.placeStop(x, y))
            return BuildResult.fail("Cannot place stop here.");

        economy.deductCost(STOP_BUILD_COST);
        return BuildResult.ok("-$" + String.format("%,d", STOP_BUILD_COST), false);
    }

    /**
     * Removes the stop at (x, y) and refunds {@link #STOP_DEMOLISH_REFUND}.
     *
     * @return success with refund message, or failure with reason
     */
    public BuildResult removeStop(int x, int y) {
        if (!gameMap.removeStop(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null || !t.hasStop())
                return BuildResult.fail("No stop here to remove.");
            return BuildResult.fail("Cannot remove stop here.");
        }
        economy.addIncome(STOP_DEMOLISH_REFUND);
        return BuildResult.ok("+$" + String.format("%,d", STOP_DEMOLISH_REFUND), true);
    }

    // ── Bridges ───────────────────────────────────────────────────────────────

    /**
     * Builds a bridge of the given type at (x, y).
     *
     * @return success with cost message, or failure with reason
     */
    public BuildResult buildBridge(int x, int y, BridgeType type) {
        if (economy.getCapital() < type.cost)
            return BuildResult.fail("Not enough funds for " + type.displayName
                    + " — need $" + String.format("%,d", type.cost) + ".");

        if (!gameMap.buildBridge(x, y, type)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null || t.getType() != TileType.WATER)
                return BuildResult.fail("Bridge must be placed on a water tile.");
            return BuildResult.fail("Water span too wide for " + type.displayName + ".");
        }

        economy.deductCost(type.cost);
        return BuildResult.ok("-$" + String.format("%,d", type.cost) + " " + type.displayName, false);
    }

    /**
     * @return true if player can afford and the tile allows a bridge of the given type
     */
    public boolean canBuildBridge(int x, int y, BridgeType type) {
        return economy.getCapital() >= type.cost && gameMap.canBuildBridge(x, y, type);
    }

    // ── Garage ────────────────────────────────────────────────────────────────

    /**
     * Builds a garage at (x, y). The tile must be empty/forest and adjacent to a road.
     *
     * @return success with cost message, or failure with reason
     */
    public BuildResult buildGarage(int x, int y) {
        if (!gameMap.canPlaceGarage(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null) return BuildResult.fail("Out of bounds.");
            TileType type = t.getType();
            if (type == TileType.WATER) return BuildResult.fail("Cannot build garage on water.");
            if (type != TileType.EMPTY && type != TileType.FOREST)
                return BuildResult.fail("Garage requires an empty tile adjacent to a road.");
            return BuildResult.fail("Garage must be adjacent to a road.");
        }
        if (economy.getCapital() < GARAGE_BUILD_COST)
            return BuildResult.fail("Not enough funds — need $" + String.format("%,d", GARAGE_BUILD_COST) + ".");

        gameMap.placeGarage(x, y);
        economy.deductCost(GARAGE_BUILD_COST);
        return BuildResult.ok("-$" + String.format("%,d", GARAGE_BUILD_COST) + " Garage built", false);
    }

    /**
     * @return true if player can afford and the tile is valid for a garage
     */
    public boolean canBuildGarage(int x, int y) {
        return economy.getCapital() >= GARAGE_BUILD_COST && gameMap.canPlaceGarage(x, y);
    }
    /**
     * Removes an existing garage and grants a partial refund.
     * @return BuildResult indicating success/failure and message
     */
    public BuildResult removeGarage(int x, int y) {
        if (!gameMap.removeGarage(x, y)) {
            return new BuildResult(false, "No garage here to remove", false);
        }
        
        economy.addIncome(BuildController.GARAGE_DEMOLISH_REFUND);
        return new BuildResult(true, "+$" + String.format("%,d", BuildController.GARAGE_DEMOLISH_REFUND), true);
    }

    // ── Traffic Lights ────────────────────────────────────────────────────────

    /**
     * Places a traffic light at (x, y). Requires a road intersection (3+ connections).
     *
     * @return success with cost message, or failure with reason
     */
    public BuildResult placeTrafficLight(int x, int y) {
        if (!gameMap.canPlaceTrafficLight(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null || t.getType() != TileType.ROAD)
                return BuildResult.fail("Traffic lights can only be placed on road intersections.");
            if (t.hasTrafficLight())
                return BuildResult.fail("This intersection already has a traffic light.");
            if (!gameMap.isIntersection(x, y))
                return BuildResult.fail("Traffic lights require a 3-way or 4-way intersection.");
            return BuildResult.fail("Cannot place traffic light here.");
        }
        if (economy.getCapital() < TRAFFIC_LIGHT_COST)
            return BuildResult.fail("Not enough funds — need $" + String.format("%,d", TRAFFIC_LIGHT_COST) + ".");

        gameMap.placeTrafficLight(x, y);
        economy.deductCost(TRAFFIC_LIGHT_COST);
        return BuildResult.ok("-$" + String.format("%,d", TRAFFIC_LIGHT_COST) + " Traffic Light", false);
    }

    /**
     * Removes the traffic light at (x, y) and refunds {@link #TRAFFIC_LIGHT_REFUND}.
     *
     * @return success with refund message, or failure with reason
     */
    public BuildResult removeTrafficLight(int x, int y) {
        if (!gameMap.removeTrafficLight(x, y)) {
            Tile t = gameMap.getTile(x, y);
            if (t == null || !t.hasTrafficLight())
                return BuildResult.fail("No traffic light here to remove.");
            return BuildResult.fail("Cannot remove traffic light here.");
        }
        economy.addIncome(TRAFFIC_LIGHT_REFUND);
        return BuildResult.ok("+$" + String.format("%,d", TRAFFIC_LIGHT_REFUND), true);
    }

    // ── Can-check pass-throughs ──────────────────────────────────────────────

    /** @return true if the tile is buildable and the player has enough funds */
    public boolean canBuildRoad(int x, int y) {
        return economy.getCapital() >= ROAD_BUILD_COST && gameMap.canBuildRoad(x, y);
    }

    /** @return true if the road at (x, y) can be demolished */
    public boolean canDemolishRoad(int x, int y) {
        return gameMap.canDemolishRoad(x, y);
    }

    /** @return true if a stop can be placed at (x, y) and the player has enough funds */
    public boolean canPlaceStop(int x, int y) {
        return economy.getCapital() >= STOP_BUILD_COST && gameMap.canPlaceStop(x, y);
    }

    /** @return true if there is a removable stop at (x, y) */
    public boolean canRemoveStop(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.getType() == TileType.ROAD && tile.hasStop();
    }

    /** @return true if a traffic light can be placed at (x, y) with available funds */
    public boolean canPlaceTrafficLight(int x, int y) {
        return economy.getCapital() >= TRAFFIC_LIGHT_COST && gameMap.canPlaceTrafficLight(x, y);
    }

    /** @return true if there is a traffic light at (x, y) to remove */
    public boolean canRemoveTrafficLight(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.hasTrafficLight();
    }
}
