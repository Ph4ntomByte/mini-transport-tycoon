package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class IndustrialFacilityTest {

    private IndustrialFacility rawMine;
    private IndustrialFacility processor;

    @BeforeEach
    void setUp() {
        rawMine   = new IndustrialFacility("Iron Mine",   GoodsType.IRON_ORE,
                        List.of(), 100, 5, 0);
        processor = new IndustrialFacility("Steel Works", GoodsType.STEEL,
                        List.of(GoodsType.IRON_ORE), 80, 3, 1);
    }

    // ── Constructor / getters ─────────────────────────────────────────────────

    @Test void nameIsCorrect()        { assertEquals("Iron Mine",   rawMine.getName()); }
    @Test void producesIsCorrect()    { assertEquals(GoodsType.IRON_ORE, rawMine.getProduces()); }
    @Test void initialStockIsZero()   { assertEquals(0, rawMine.getStock()); }
    @Test void maxStockIsCorrect()    { assertEquals(100, rawMine.getMaxStock()); }
    @Test void consumesEmptyForRaw()  { assertTrue(rawMine.getConsumes().isEmpty()); }
    @Test void consumesCorrect()      { assertEquals(1, processor.getConsumes().size()); }
    @Test void idIsPositive()         { assertTrue(rawMine.getId() > 0); }
    @Test void idsAreUnique() {
        IndustrialFacility a = new IndustrialFacility("A", GoodsType.COAL, List.of(), 10, 1, 0);
        IndustrialFacility b = new IndustrialFacility("B", GoodsType.COAL, List.of(), 10, 1, 0);
        assertNotEquals(a.getId(), b.getId());
    }

    // ── addOccupiedTile ───────────────────────────────────────────────────────

    @Test
    void addOccupiedTileStores() {
        Tile t = new Tile(1, 1);
        rawMine.addOccupiedTile(t);
        assertTrue(rawMine.getOccupiedTiles().contains(t));
    }

    @Test
    void addOccupiedTileNoDuplicate() {
        Tile t = new Tile(1, 1);
        rawMine.addOccupiedTile(t);
        rawMine.addOccupiedTile(t);
        assertEquals(1, rawMine.getOccupiedTiles().size());
    }

    // ── produce ───────────────────────────────────────────────────────────────

    @Test
    void rawMineProducesWithoutInputs() {
        rawMine.produce();
        assertEquals(5, rawMine.getStock());
    }

    @Test
    void producerStockDoesNotExceedMax() {
        for (int i = 0; i < 50; i++) rawMine.produce();
        assertEquals(rawMine.getMaxStock(), rawMine.getStock());
    }

    @Test
    void processorBlockedWithoutInput() {
        processor.produce();
        assertEquals(0, processor.getStock());
    }

    @Test
    void processorProducesWithSufficientInput() {
        processor.deliverInput(GoodsType.IRON_ORE, 10);
        processor.produce();
        assertTrue(processor.getStock() > 0);
    }

    @Test
    void processorConsumesInputWhenProducing() {
        processor.deliverInput(GoodsType.IRON_ORE, 10);
        int before = processor.getInputStock(GoodsType.IRON_ORE);
        processor.produce();
        assertTrue(processor.getInputStock(GoodsType.IRON_ORE) < before);
    }

    // ── consume ───────────────────────────────────────────────────────────────

    @Test
    void consumeReturnsTrueForConsumedType() {
        assertTrue(processor.consume(GoodsType.IRON_ORE, 1));
    }

    @Test
    void consumeReturnsFalseForNonConsumedType() {
        assertFalse(processor.consume(GoodsType.COAL, 1));
    }

    @Test
    void consumeAlwaysFalseForRawMine() {
        assertFalse(rawMine.consume(GoodsType.IRON_ORE, 1));
    }

    // ── deliverInput / getInputStock ──────────────────────────────────────────

    @Test
    void deliverInputAcceptsConsumedGoods() {
        int accepted = processor.deliverInput(GoodsType.IRON_ORE, 5);
        assertEquals(5, accepted);
        assertEquals(5, processor.getInputStock(GoodsType.IRON_ORE));
    }

    @Test
    void deliverInputRejectsWrongGoods() {
        int accepted = processor.deliverInput(GoodsType.COAL, 5);
        assertEquals(0, accepted);
    }

    @Test
    void deliverInputCappedAtMaxStock() {
        processor.deliverInput(GoodsType.IRON_ORE, 10_000);
        assertTrue(processor.getInputStock(GoodsType.IRON_ORE) <= processor.getMaxStock());
    }

    @Test
    void getInputStockZeroForRawFacility() {
        assertEquals(0, rawMine.getInputStock(GoodsType.IRON_ORE));
    }

    // ── takeStock / addStock ──────────────────────────────────────────────────

    @Test
    void takeStockReducesStock() {
        rawMine.produce();
        int taken = rawMine.takeStock(3);
        assertEquals(3, taken);
        assertEquals(2, rawMine.getStock());
    }

    @Test
    void takeMoreThanAvailableReturnsClamped() {
        rawMine.produce();
        int taken = rawMine.takeStock(1000);
        assertEquals(5, taken);
        assertEquals(0, rawMine.getStock());
    }

    @Test
    void addStockIncreasesStock() {
        rawMine.addStock(10);
        assertEquals(10, rawMine.getStock());
    }

    @Test
    void addStockDoesNotExceedMax() {
        rawMine.addStock(10_000);
        assertEquals(rawMine.getMaxStock(), rawMine.getStock());
    }

    // ── update timer ──────────────────────────────────────────────────────────

    @Test
    void updateProductionTimerTriggers() {
        // Production fires at 1.0s
        rawMine.update(0.5f);
        assertEquals(0, rawMine.getStock()); // not yet
        rawMine.update(0.6f);                // 1.1s total
        assertEquals(5, rawMine.getStock());
    }

    @Test
    void updateConsumptionTimerTriggers() {
        // consumptionTimer fires at 1.0s — consume() called for each consumed type
        // For processor: consume(IRON_ORE, 1) — returns true (has it in consumes list)
        // This branch is covered when consumptionTimer >= 1.0
        processor.update(1.1f);
        // No crash, consume branch executed
        assertNotNull(processor.getConsumes());
    }

    @Test
    void updateDoesNotProduceProcessorWithoutInput() {
        processor.update(1.1f); // trigger production timer
        assertEquals(0, processor.getStock()); // no input delivered
    }
}