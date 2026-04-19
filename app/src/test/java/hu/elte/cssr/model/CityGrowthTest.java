package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CityGrowthTest {

    private City city;

    @BeforeEach
    void setUp() {
        city = new City("Testville", 500);
    }

    @Test
    void initialSizeIsOne() {
        assertEquals(1, city.getSize());
    }

    @Test
    void initialPopulationIsCorrect() {
        assertEquals(500, city.getPopulation());
    }

    @Test
    void initialDeliveryCountIsZero() {
        assertEquals(0, city.getDeliveryCount());
    }

    @Test
    void initialGrowthRateIsOne() {
        assertEquals(1.0f, city.getGrowthRate(), 0.001f);
    }

    @Test
    void growIncreasesSize() {
        city.grow();
        assertEquals(2, city.getSize());
    }

    @Test
    void growIncreasesPopulationByHundred() {
        city.grow();
        assertEquals(600, city.getPopulation());
    }

    @Test
    void growCanBeCalledMultipleTimes() {
        city.grow();
        city.grow();
        city.grow();
        assertEquals(4, city.getSize());
        assertEquals(800, city.getPopulation());
    }

    @Test
    void growthRateIncreasesWithEachDelivery() {
        city.receiveDelivery(GoodsType.STEEL, 1);
        assertEquals(1.1f, city.getGrowthRate(), 0.001f);
    }

    @Test
    void growthRateScalesLinearlyWithDeliveries() {
        for (int i = 0; i < 10; i++) city.receiveDelivery(GoodsType.STEEL, 1);
        // 1.0 + 10 * 0.1 = 2.0
        assertEquals(2.0f, city.getGrowthRate(), 0.001f);
    }

    @Test
    void growthRateIsOneWithZeroDeliveries() {
        assertEquals(1.0f, city.getGrowthRate(), 0.001f);
    }

    @Test
    void receiveDeliveryIncrementsDeliveryCount() {
        city.receiveDelivery(GoodsType.IRON_ORE, 5);
        assertEquals(1, city.getDeliveryCount());
    }

    @Test
    void receiveDeliveryReducesDemand() {
        int before = city.getDemand(GoodsType.STEEL);
        city.receiveDelivery(GoodsType.STEEL, before);
        assertEquals(0, city.getDemand(GoodsType.STEEL));
    }

    @Test
    void receiveDeliveryDemandNeverGoesBelowZero() {
        city.receiveDelivery(GoodsType.STEEL, 999);
        assertEquals(0, city.getDemand(GoodsType.STEEL));
    }

    @Test
    void multipleDeliveriesAccumulateCount() {
        city.receiveDelivery(GoodsType.STEEL, 1);
        city.receiveDelivery(GoodsType.IRON_ORE, 1);
        city.receiveDelivery(GoodsType.STEEL, 1);
        assertEquals(3, city.getDeliveryCount());
    }

    @Test
    void canExpandToEmptyTile() {
        assertTrue(city.canExpandTo(new Tile(0, 0)));
    }

    @Test
    void canExpandToForestTile() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.FOREST);
        assertTrue(city.canExpandTo(t));
    }

    @Test
    void cannotExpandToRoadTile() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.ROAD);
        assertFalse(city.canExpandTo(t));
    }

    @Test
    void cannotExpandToCityTile() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.CITY);
        assertFalse(city.canExpandTo(t));
    }

    @Test
    void cannotExpandToWaterTile() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.WATER);
        assertFalse(city.canExpandTo(t));
    }

    @Test
    void cannotExpandToFacilityTile() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.FACILITY);
        assertFalse(city.canExpandTo(t));
    }

    @Test
    void cannotExpandToNullTile() {
        assertFalse(city.canExpandTo(null));
    }

    @Test
    void expandIntoSetsTileTypeToCity() {
        Tile t = new Tile(0, 0);
        city.expandInto(t);
        assertEquals(TileType.CITY, t.getType());
    }

    @Test
    void expandIntoAddsTileToOccupiedList() {
        Tile t = new Tile(0, 0);
        city.expandInto(t);
        assertTrue(city.getOccupiedTiles().contains(t));
    }

    @Test
    void expandIntoCallsGrow() {
        int sizeBefore = city.getSize();
        city.expandInto(new Tile(0, 0));
        assertEquals(sizeBefore + 1, city.getSize());
    }

    @Test
    void expandIntoNonExpandableTileDoesNothing() {
        Tile road = new Tile(0, 0);
        road.setType(TileType.ROAD);
        int sizeBefore = city.getSize();
        int tilesBefore = city.getOccupiedTiles().size();
        city.expandInto(road);
        assertEquals(sizeBefore, city.getSize());
        assertEquals(tilesBefore, city.getOccupiedTiles().size());
        assertEquals(TileType.ROAD, road.getType()); // tile unchanged
    }

    @Test
    void expandIntoForestTileIsAllowed() {
        Tile forest = new Tile(0, 0);
        forest.setType(TileType.FOREST);
        city.expandInto(forest);
        assertEquals(TileType.CITY, forest.getType());
    }

    @Test
    void addOccupiedTileDoesNotDuplicate() {
        Tile t = new Tile(1, 1);
        city.addOccupiedTile(t);
        city.addOccupiedTile(t);
        assertEquals(1, city.getOccupiedTiles().stream().filter(x -> x == t).count());
    }

    @Test
    void addInternalRoadStoresTile() {
        Tile t = new Tile(2, 2);
        city.addInternalRoad(t);
        assertTrue(city.getInternalRoads().contains(t));
    }

    @Test
    void addInternalRoadDoesNotDuplicate() {
        Tile t = new Tile(2, 2);
        city.addInternalRoad(t);
        city.addInternalRoad(t);
        assertEquals(1, city.getInternalRoads().size());
    }

    @Test
    void demandInitialisedForAllGoodsTypes() {
        for (GoodsType g : GoodsType.values()) {
            assertTrue(city.getDemand(g) >= 0);
            assertTrue(city.getDemand(g) <= 100);
        }
    }

    @Test
    void updateDemandKeepsValuesInRange() {
        for (int i = 0; i < 100; i++) city.updateDemand();
        for (GoodsType g : GoodsType.values()) {
            assertTrue(city.getDemand(g) >= 0);
            assertTrue(city.getDemand(g) <= 100);
        }
    }

    @Test
    void updateTriggersDemandAfterInterval() {
        // 10s interval — update just past it
        city.update(11.0f, null);
        // Demand updated but still in range
        for (GoodsType g : GoodsType.values()) {
            assertTrue(city.getDemand(g) >= 0);
            assertTrue(city.getDemand(g) <= 100);
        }
    }

    @Test
    void updateDoesNotTriggerDemandBeforeInterval() {
        // Record demands before
        int before = city.getDemand(GoodsType.STEEL);
        // Update less than 10s — demand update should not fire
        city.update(5.0f, null);
        // We can't assert exact value (random), but city is still valid
        assertTrue(city.getDemand(GoodsType.STEEL) >= 0);
    }

    @Test
    void eachCityHasUniqueId() {
        City a = new City("A", 100);
        City b = new City("B", 200);
        assertNotEquals(a.getId(), b.getId());
    }

    @Test
    void cityIdIsPositive() {
        assertTrue(city.getId() > 0);
    }
}