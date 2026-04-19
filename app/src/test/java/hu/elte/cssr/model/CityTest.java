package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CityTest {

    private City city;

    @BeforeEach
    void setUp() {
        city = new City("Testville", 500);
    }

    @Test
    void nameAndPopulationAreCorrect() {
        assertEquals("Testville", city.getName());
        assertEquals(500, city.getPopulation());
    }

    @Test
    void initialSizeIsOne() {
        assertEquals(1, city.getSize());
    }

    @Test
    void initialDeliveryCountIsZero() {
        assertEquals(0, city.getDeliveryCount());
    }

    @Test
    void demandInitialisedForAllGoodsTypes() {
        for (GoodsType type : GoodsType.values()) {
            assertTrue(city.getDemand(type) >= 0);
        }
    }

    @Test
    void receiveDeliveryIncrementsCounter() {
        city.receiveDelivery(GoodsType.IRON_ORE, 10);
        assertEquals(1, city.getDeliveryCount());
    }

    @Test
    void receiveDeliveryReducesDemand() {
        int before = city.getDemand(GoodsType.IRON_ORE);
        city.receiveDelivery(GoodsType.IRON_ORE, before + 100);
        assertEquals(0, city.getDemand(GoodsType.IRON_ORE));
    }

    @Test
    void growIncreasesPopulationAndSize() {
        int popBefore  = city.getPopulation();
        int sizeBefore = city.getSize();
        city.grow();
        assertEquals(popBefore  + 100, city.getPopulation());
        assertEquals(sizeBefore + 1,   city.getSize());
    }

    @Test
    void canExpandToEmptyTile() {
        Tile t = new Tile(0, 0);
        assertTrue(city.canExpandTo(t));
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
    void cannotExpandToNullTile() {
        assertFalse(city.canExpandTo(null));
    }

    @Test
    void expandIntoChangesTileTypeAndGrows() {
        Tile t = new Tile(0, 0);
        int sizeBefore = city.getSize();
        city.expandInto(t);
        assertEquals(TileType.CITY, t.getType());
        assertEquals(sizeBefore + 1, city.getSize());
        assertTrue(city.getOccupiedTiles().contains(t));
    }

    @Test
    void expandIntoNonExpandableTileDoesNothing() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.WATER);
        int sizeBefore = city.getSize();
        city.expandInto(t);
        assertEquals(sizeBefore, city.getSize());
    }

    @Test
    void growthRateIsOneWithNoDeliveries() {
        assertEquals(1.0f, city.getGrowthRate(), 0.001f);
    }

    @Test
    void growthRateIncreasesWithDeliveries() {
        city.receiveDelivery(GoodsType.WOOD, 5);
        assertTrue(city.getGrowthRate() > 1.0f);
    }

    @Test
    void addOccupiedTileDoesNotDuplicate() {
        Tile t = new Tile(1, 1);
        city.addOccupiedTile(t);
        city.addOccupiedTile(t);
        assertEquals(1, city.getOccupiedTiles().stream().filter(x -> x == t).count());
    }

    @Test
    void addInternalRoad() {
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
    void updateDemandKeepsValuesInRange() {
        for (int i = 0; i < 50; i++) city.updateDemand();
        for (GoodsType type : GoodsType.values()) {
            int d = city.getDemand(type);
            assertTrue(d >= 0 && d <= 100, "Demand out of range: " + d);
        }
    }

    @Test
    void updateTriggersAfterInterval() {
        // After 10+ seconds of elapsed time, demand should have been updated
        city.update(11.0f, null);
        // We can't assert exact values (random), just that it didn't crash
        for (GoodsType type : GoodsType.values()) {
            assertTrue(city.getDemand(type) >= 0);
        }
    }

    @Test
    void idIsPositiveAndUnique() {
        City other = new City("Other", 100);
        assertTrue(city.getId() > 0);
        assertNotEquals(city.getId(), other.getId());
    }
}
