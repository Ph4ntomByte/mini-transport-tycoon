package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuildActionHandlerTest {

    private GameMap map;
    private Economy economy;
    private BuildActionHandler handler;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
        economy = new Economy(500_000);
        handler = new BuildActionHandler(map, economy);
    }

    // ── Road ─────────────────────────────────────────────────────────────────

    @Test
    void buildRoadSucceedsOnEmptyTile() {
        var r = handler.buildRoad(5, 5);
        assertTrue(r.success());
        assertEquals(TileType.ROAD, map.getTile(5, 5).getType());
    }

    @Test
    void buildRoadDeductsCost() {
        float before = economy.getCapital();
        handler.buildRoad(5, 5);
        assertEquals(before - BuildActionHandler.ROAD_BUILD_COST, economy.getCapital(), 0.01f);
    }

    @Test
    void buildRoadOnForestDeductsExtraCost() {
        map.getTile(5, 5).setType(TileType.FOREST);
        float before = economy.getCapital();
        handler.buildRoad(5, 5);
        float expected = before - BuildActionHandler.ROAD_BUILD_COST - BuildActionHandler.ROAD_FOREST_EXTRA_COST;
        assertEquals(expected, economy.getCapital(), 0.01f);
    }

    @Test
    void buildRoadFailsOnWater() {
        map.getTile(5, 5).setType(TileType.WATER);
        var r = handler.buildRoad(5, 5);
        assertFalse(r.success());
        assertNotNull(r.message());
        assertFalse(r.message().isEmpty());
    }

    @Test
    void buildRoadFailsOnExistingRoad() {
        map.buildRoad(5, 5);
        var r = handler.buildRoad(5, 5);
        assertFalse(r.success());
    }

    @Test
    void buildRoadFailsWhenInsufficientFunds() {
        Economy poor = new Economy(100);
        BuildActionHandler poorHandler = new BuildActionHandler(map, poor);
        var r = poorHandler.buildRoad(5, 5);
        assertFalse(r.success());
        assertTrue(r.message().contains("funds"));
    }

    @Test
    void buildRoadFailsMessageIsNonEmpty() {
        map.getTile(5, 5).setType(TileType.WATER);
        var r = handler.buildRoad(5, 5);
        assertFalse(r.message().isEmpty());
    }

    // ── Demolish road ─────────────────────────────────────────────────────────

    @Test
    void demolishRoadSucceeds() {
        map.buildRoad(5, 5);
        var r = handler.demolishRoad(5, 5);
        assertTrue(r.success());
        assertTrue(r.isIncome());
        assertEquals(TileType.EMPTY, map.getTile(5, 5).getType());
    }

    @Test
    void demolishRoadRefundsCapital() {
        map.buildRoad(5, 5);
        float before = economy.getCapital();
        handler.demolishRoad(5, 5);
        assertEquals(before + BuildActionHandler.ROAD_DEMOLISH_REFUND, economy.getCapital(), 0.01f);
    }

    @Test
    void demolishRoadFailsOnNonRoad() {
        var r = handler.demolishRoad(5, 5);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    @Test
    void demolishRoadFailsWhenStopPresent() {
        // placeStop sets hasStop=true on the road tile (adjacent to Northville city at 2-4,2-4)
        map.buildRoad(5, 3);
        map.placeStop(5, 3);
        var r = handler.demolishRoad(5, 3);
        assertFalse(r.success());
        assertTrue(r.message().toLowerCase().contains("stop"));
    }

    // ── Stop ─────────────────────────────────────────────────────────────────

    @Test
    void placeStopSucceedsAdjacentToCity() {
        // Northville is placed at (2,2)-(4,4) in a 20x20 map
        map.buildRoad(5, 3);
        var r = handler.placeStop(5, 3);
        assertTrue(r.success());
        assertFalse(r.isIncome());
    }

    @Test
    void placeStopDeductsCost() {
        map.buildRoad(5, 3);
        float before = economy.getCapital();
        handler.placeStop(5, 3);
        assertEquals(before - BuildActionHandler.STOP_BUILD_COST, economy.getCapital(), 0.01f);
    }

    @Test
    void placeStopFailsOnNonRoad() {
        var r = handler.placeStop(5, 5);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    @Test
    void placeStopFailsWhenNotAdjacentToCityOrFacility() {
        map.buildRoad(15, 15);
        var r = handler.placeStop(15, 15);
        assertFalse(r.success());
    }

    @Test
    void placeStopFailsWhenInsufficientFunds() {
        map.buildRoad(5, 3);
        Economy poor = new Economy(100);
        BuildActionHandler poorHandler = new BuildActionHandler(map, poor);
        var r = poorHandler.placeStop(5, 3);
        assertFalse(r.success());
        assertTrue(r.message().contains("funds"));
    }

    @Test
    void removeStopSucceeds() {
        map.buildRoad(5, 3);
        map.placeStop(5, 3);
        var r = handler.removeStop(5, 3);
        assertTrue(r.success());
        assertTrue(r.isIncome());
    }

    @Test
    void removeStopRefundsCapital() {
        map.buildRoad(5, 3);
        map.placeStop(5, 3);
        float before = economy.getCapital();
        handler.removeStop(5, 3);
        assertEquals(before + BuildActionHandler.STOP_DEMOLISH_REFUND, economy.getCapital(), 0.01f);
    }

    @Test
    void removeStopFailsWhenNoStop() {
        map.buildRoad(5, 5);
        var r = handler.removeStop(5, 5);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    // ── Bridge ────────────────────────────────────────────────────────────────

    @Test
    void buildBridgeSucceeds() {
        map.getTile(5, 5).setType(TileType.WATER);
        var r = handler.buildBridge(5, 5, BridgeType.WOODEN);
        assertTrue(r.success());
        assertEquals(TileType.BRIDGE, map.getTile(5, 5).getType());
    }

    @Test
    void buildBridgeDeductsCost() {
        map.getTile(5, 5).setType(TileType.WATER);
        float before = economy.getCapital();
        handler.buildBridge(5, 5, BridgeType.WOODEN);
        assertEquals(before - BridgeType.WOODEN.cost, economy.getCapital(), 0.01f);
    }

    @Test
    void buildBridgeFailsOnNonWater() {
        var r = handler.buildBridge(5, 5, BridgeType.WOODEN);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    @Test
    void buildBridgeFailsWhenInsufficientFunds() {
        map.getTile(5, 5).setType(TileType.WATER);
        Economy poor = new Economy(100);
        BuildActionHandler poorHandler = new BuildActionHandler(map, poor);
        var r = poorHandler.buildBridge(5, 5, BridgeType.WOODEN);
        assertFalse(r.success());
        assertTrue(r.message().contains("funds"));
    }

    // ── Garage ────────────────────────────────────────────────────────────────

    @Test
    void buildGarageSucceedsAdjacentToRoad() {
        map.buildRoad(5, 5);
        var r = handler.buildGarage(5, 6);
        assertTrue(r.success());
        assertEquals(TileType.GARAGE, map.getTile(5, 6).getType());
    }

    @Test
    void buildGarageDeductsCost() {
        map.buildRoad(5, 5);
        float before = economy.getCapital();
        handler.buildGarage(5, 6);
        assertEquals(before - BuildActionHandler.GARAGE_BUILD_COST, economy.getCapital(), 0.01f);
    }

    @Test
    void buildGarageFailsWithNoAdjacentRoad() {
        var r = handler.buildGarage(10, 10);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    @Test
    void buildGarageFailsOnWater() {
        map.getTile(5, 5).setType(TileType.WATER);
        var r = handler.buildGarage(5, 5);
        assertFalse(r.success());
        assertTrue(r.message().toLowerCase().contains("water"));
    }

    @Test
    void buildGarageFailsWhenInsufficientFunds() {
        map.buildRoad(5, 5);
        Economy poor = new Economy(100);
        BuildActionHandler poorHandler = new BuildActionHandler(map, poor);
        var r = poorHandler.buildGarage(5, 6);
        assertFalse(r.success());
        assertTrue(r.message().contains("funds"));
    }

    // ── Traffic Light ─────────────────────────────────────────────────────────

    @Test
    void placeTrafficLightSucceedsAtIntersection() {
        // Build a 3-way intersection
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        map.buildRoad(4, 5);
        map.buildRoad(5, 6);
        var r = handler.placeTrafficLight(5, 5);
        assertTrue(r.success());
        assertTrue(map.getTile(5, 5).hasTrafficLight());
    }

    @Test
    void placeTrafficLightDeductsCost() {
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        map.buildRoad(4, 5);
        map.buildRoad(5, 6);
        float before = economy.getCapital();
        handler.placeTrafficLight(5, 5);
        assertEquals(before - BuildActionHandler.TRAFFIC_LIGHT_COST, economy.getCapital(), 0.01f);
    }

    @Test
    void placeTrafficLightFailsOnNonIntersection() {
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        var r = handler.placeTrafficLight(5, 5);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    @Test
    void removeTrafficLightSucceeds() {
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        map.buildRoad(4, 5);
        map.buildRoad(5, 6);
        map.placeTrafficLight(5, 5);
        var r = handler.removeTrafficLight(5, 5);
        assertTrue(r.success());
        assertTrue(r.isIncome());
        assertFalse(map.getTile(5, 5).hasTrafficLight());
    }

    @Test
    void removeTrafficLightRefundsCapital() {
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        map.buildRoad(4, 5);
        map.buildRoad(5, 6);
        map.placeTrafficLight(5, 5);
        float before = economy.getCapital();
        handler.removeTrafficLight(5, 5);
        assertEquals(before + BuildActionHandler.TRAFFIC_LIGHT_REFUND, economy.getCapital(), 0.01f);
    }

    @Test
    void removeTrafficLightFailsWhenNonePresent() {
        map.buildRoad(5, 5);
        var r = handler.removeTrafficLight(5, 5);
        assertFalse(r.success());
        assertFalse(r.message().isEmpty());
    }

    // ── Can-check methods ─────────────────────────────────────────────────────

    @Test
    void canBuildRoadTrueOnEmptyTile() {
        assertTrue(handler.canBuildRoad(5, 5));
    }

    @Test
    void canBuildRoadFalseOnWater() {
        map.getTile(5, 5).setType(TileType.WATER);
        assertFalse(handler.canBuildRoad(5, 5));
    }

    @Test
    void canDemolishRoadTrueWhenRoadExists() {
        map.buildRoad(5, 5);
        assertTrue(handler.canDemolishRoad(5, 5));
    }

    @Test
    void canDemolishRoadFalseWhenEmpty() {
        assertFalse(handler.canDemolishRoad(5, 5));
    }

    @Test
    void canRemoveStopTrueWhenStopExists() {
        map.buildRoad(5, 3);
        map.placeStop(5, 3);
        assertTrue(handler.canRemoveStop(5, 3));
    }

    @Test
    void canRemoveStopFalseWhenNoStop() {
        map.buildRoad(5, 5);
        assertFalse(handler.canRemoveStop(5, 5));
    }

    @Test
    void canBuildBridgeTrueOnWater() {
        map.getTile(5, 5).setType(TileType.WATER);
        assertTrue(handler.canBuildBridge(5, 5, BridgeType.WOODEN));
    }

    @Test
    void canBuildGarageTrueAdjacentToRoad() {
        map.buildRoad(5, 5);
        assertTrue(handler.canBuildGarage(5, 6));
    }

    @Test
    void failureMessageIsNeverNull() {
        // All failure results must have a non-null, non-empty message
        var r = handler.buildRoad(-1, -1);
        assertNotNull(r.message());
        assertFalse(r.message().isEmpty());
    }
}
