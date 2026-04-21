package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuildControllerTest {

    private GameMap gameMap;
    private Economy economy;
    private BuildController controller;

    @BeforeEach
    void setUp() {
        gameMap = new GameMap(50, 50);
        economy = new Economy(500_000);

        controller = new BuildController(
            gameMap,
            economy,
            () -> {},
            (msg, isIncome) -> {},
            () -> {}
        );
    }

    @Test
    void testBuildRoadSuccess() {
        assertTrue(controller.buildRoad(10, 10));
        assertEquals(TileType.ROAD, gameMap.getTile(10, 10).getType());
        assertTrue(economy.getCapital() < 500_000);
    }

    @Test
    void testBuildRoadOnForestCostsExtra() {
        gameMap.getTile(11, 11).setType(TileType.FOREST);
        float capitalBefore = economy.getCapital();
        
        controller.buildRoad(11, 11);
        
        float costDeducted = capitalBefore - economy.getCapital();
        assertEquals(BuildController.ROAD_BUILD_COST + BuildController.ROAD_FOREST_EXTRA_COST, costDeducted, 0.01f);
    }

    @Test
    void testBuildRoadInsufficientFunds() {
        economy.deductCost((int) economy.getCapital() - 1000);
        
        assertFalse(controller.buildRoad(12, 12));
    }

    @Test
    void testDemolishRoadSuccess() {
        controller.buildRoad(13, 13);
        float capitalBefore = economy.getCapital();
        
        assertTrue(controller.demolishRoad(13, 13));
        
        assertEquals(TileType.EMPTY, gameMap.getTile(13, 13).getType());
        assertEquals(capitalBefore + BuildController.ROAD_DEMOLISH_REFUND, economy.getCapital(), 0.01f);
    }

    @Test
    void testDemolishRoadWithStop() {
        controller.buildRoad(14, 14);
        gameMap.getTile(15, 14).setType(TileType.CITY);
        controller.placeStop(14, 14);
        
        assertFalse(controller.demolishRoad(14, 14));
    }

    @Test
    void testPlaceStopSuccess() {
        controller.buildRoad(20, 20);
        gameMap.getTile(21, 20).setType(TileType.CITY);
        
        assertTrue(controller.placeStop(20, 20));
        assertTrue(gameMap.getTile(20, 20).hasStop());
    }

    @Test
    void testPlaceStopInsufficientFunds() {
        controller.buildRoad(22, 22);
        gameMap.getTile(23, 22).setType(TileType.CITY);
        economy.deductCost((int) economy.getCapital() - 5000);
        
        assertFalse(controller.placeStop(22, 22));
    }

    @Test
    void testRemoveStopSuccess() {
        controller.buildRoad(25, 25);
        gameMap.getTile(26, 25).setType(TileType.CITY);
        controller.placeStop(25, 25);
        float capitalBefore = economy.getCapital();
        
        assertTrue(controller.removeStop(25, 25));
        
        assertFalse(gameMap.getTile(25, 25).hasStop());
        assertEquals(capitalBefore + BuildController.STOP_DEMOLISH_REFUND, economy.getCapital(), 0.01f);
    }

    @Test
    void testCanBuildBridgeWithFunds() {
        gameMap.getTile(35, 35).setType(TileType.WATER);
        gameMap.getTile(36, 35).setType(TileType.WATER);
        
        assertTrue(controller.canBuildBridge(35, 35, BridgeType.WOODEN));
    }

    @Test
    void testCanBuildBridgeInsufficientFunds() {
        gameMap.getTile(40, 40).setType(TileType.WATER);
        economy.deductCost((int) economy.getCapital() - 1000);
        
        assertFalse(controller.canBuildBridge(40, 40, BridgeType.WOODEN));
    }

    @Test
    void testBuildGarageAdjacentToRoad() {
        controller.buildRoad(48, 48);
        
        assertTrue(controller.buildGarage(47, 48));
    }

    @Test
    void testBuildGarageInsufficientFunds() {
        controller.buildRoad(46, 46);
        economy.deductCost((int) economy.getCapital() - 10000);
        
        assertFalse(controller.buildGarage(45, 46));
    }

    @Test
    void testRemoveGarageSuccess() {
        controller.buildRoad(25, 35);
        controller.buildGarage(24, 35);
        float capitalBefore = economy.getCapital();
        
        assertTrue(controller.removeGarage(24, 35));
        
        assertEquals(TileType.EMPTY, gameMap.getTile(24, 35).getType());
        assertEquals(capitalBefore + BuildController.GARAGE_DEMOLISH_REFUND, economy.getCapital(), 0.01f);
    }

    @Test
    void testRemoveGarageNotPresent() {
        assertFalse(controller.removeGarage(24, 36));
    }

    @Test
    void testCanBuildRoadWithFunds() {
        assertTrue(controller.canBuildRoad(18, 18));
    }

    @Test
    void testCanBuildRoadInsufficientFunds() {
        economy.deductCost((int) economy.getCapital() - 1000);
        
        assertFalse(controller.canBuildRoad(19, 19));
    }

    @Test
    void testCanDemolishRoad() {
        controller.buildRoad(20, 20);
        
        assertTrue(controller.canDemolishRoad(20, 20));
    }

    @Test
    void testCanPlaceStopWithFunds() {
        controller.buildRoad(30, 30);
        gameMap.getTile(31, 30).setType(TileType.CITY);
        
        assertTrue(controller.canPlaceStop(30, 30));
    }

    @Test
    void testCanRemoveStop() {
        controller.buildRoad(32, 32);
        gameMap.getTile(33, 32).setType(TileType.CITY);
        controller.placeStop(32, 32);
        
        assertTrue(controller.canRemoveStop(32, 32));
    }

    @Test
    void testBuildRoadOnEmptyTile() {
        assertTrue(controller.buildRoad(40, 40));
        assertEquals(TileType.ROAD, gameMap.getTile(40, 40).getType());
    }

    @Test
    void testBuildMultipleRoads() {
        controller.buildRoad(42, 42);
        controller.buildRoad(43, 42);
        controller.buildRoad(44, 42);
        
        assertEquals(TileType.ROAD, gameMap.getTile(42, 42).getType());
        assertEquals(TileType.ROAD, gameMap.getTile(43, 42).getType());
        assertEquals(TileType.ROAD, gameMap.getTile(44, 42).getType());
    }

    @Test
    void testBuildMultipleGarages() {
        controller.buildRoad(25, 25);
        controller.buildGarage(24, 25);
        controller.buildGarage(26, 25);
        
        assertEquals(TileType.GARAGE, gameMap.getTile(24, 25).getType());
        assertEquals(TileType.GARAGE, gameMap.getTile(26, 25).getType());
    }

    @Test
    void testStopPlacementRequiresAdjacency() {
        controller.buildRoad(50, 50);
        
        assertFalse(controller.placeStop(50, 50));
    }

    @Test
    void testRoadCostsConstant() {
        assertTrue(BuildController.ROAD_BUILD_COST > 0);
        assertTrue(BuildController.ROAD_DEMOLISH_REFUND > 0);
        assertTrue(BuildController.ROAD_FOREST_EXTRA_COST > 0);
    }

    @Test
    void testStopCostsConstant() {
        assertTrue(BuildController.STOP_BUILD_COST > 0);
        assertTrue(BuildController.STOP_DEMOLISH_REFUND > 0);
    }

    @Test
    void testGarageCostsConstant() {
        assertTrue(BuildController.GARAGE_BUILD_COST > 0);
        assertTrue(BuildController.GARAGE_DEMOLISH_REFUND > 0);
    }

    @Test
    void testBridgeTypeEnum() {
        assertNotNull(BridgeType.WOODEN);
        assertNotNull(BridgeType.STONE);
    }

    @Test
    void testEconomyDeduction() {
        float before = economy.getCapital();
        int cost = 1000;
        economy.deductCost(cost);
        float after = economy.getCapital();
        
        assertEquals(before - cost, after, 0.01f);
    }

    @Test
    void testGameMapInitialization() {
        assertNotNull(gameMap);
        assertEquals(50, gameMap.getWidth());
        assertEquals(50, gameMap.getHeight());
    }
}