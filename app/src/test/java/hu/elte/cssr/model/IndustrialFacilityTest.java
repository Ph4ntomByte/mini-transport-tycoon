package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class IndustrialFacilityTest {

    private IndustrialFacility ironMine;

    @BeforeEach
    void setUp() {
        ironMine = new IndustrialFacility("Iron Mine", GoodsType.IRON_ORE,
            List.of(), 100, 5, 0);
    }

    @Test
    void initialStockIsZero() {
        assertEquals(0, ironMine.getStock());
    }

    @Test
    void produceIncreasesStock() {
        ironMine.produce();
        assertEquals(5, ironMine.getStock());
    }

    @Test
    void stockDoesNotExceedMax() {
        for (int i = 0; i < 30; i++) ironMine.produce();
        assertEquals(100, ironMine.getStock());
    }

    @Test
    void takeStockReducesStock() {
        ironMine.produce();
        int taken = ironMine.takeStock(3);
        assertEquals(3, taken);
        assertEquals(2, ironMine.getStock());
    }

    @Test
    void takeMoreThanAvailableReturnsClamped() {
        ironMine.produce();
        int taken = ironMine.takeStock(100);
        assertEquals(5, taken);
        assertEquals(0, ironMine.getStock());
    }

    @Test
    void addStockIncreasesStock() {
        ironMine.addStock(20);
        assertEquals(20, ironMine.getStock());
    }

    @Test
    void addStockDoesNotExceedMax() {
        ironMine.addStock(200);
        assertEquals(100, ironMine.getStock());
    }

    @Test
    void nameAndProducesAreCorrect() {
        assertEquals("Iron Mine", ironMine.getName());
        assertEquals(GoodsType.IRON_ORE, ironMine.getProduces());
    }

    @Test
    void occupiedTilesCanBeAdded() {
        Tile tile = new Tile(1, 1);
        ironMine.addOccupiedTile(tile);
        assertEquals(1, ironMine.getOccupiedTiles().size());
    }

    @Test
    void addSameTileTwiceDoesNotDuplicate() {
        Tile tile = new Tile(1, 1);
        ironMine.addOccupiedTile(tile);
        ironMine.addOccupiedTile(tile);
        assertEquals(1, ironMine.getOccupiedTiles().size());
    }

    @Test
    void updateCallsProductionTimer() {
        ironMine.update(0.5f);
        assertEquals(0, ironMine.getStock());
        ironMine.update(0.6f);
        assertEquals(5, ironMine.getStock());
    }
}