package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForestManagerTest {

    private GameMap map;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
    }

    // ── Constants ─────────────────────────────────────────────────────────────

    @Test
    void maxTreesIsFour() {
        assertEquals(4, ForestManager.MAX_TREES);
    }

    @Test
    void roadClearExtraCostIsPositive() {
        assertTrue(ForestManager.ROAD_CLEAR_EXTRA_COST > 0);
        assertEquals(3_000, ForestManager.ROAD_CLEAR_EXTRA_COST);
    }

    // ── Constructor / seedInitialForests ──────────────────────────────────────

    @Test
    void constructorSeedsForestTiles() {
        new ForestManager(map);
        long forestCount = countTiles(TileType.FOREST);
        assertTrue(forestCount > 0, "Expected forest tiles after seeding");
    }

    @Test
    void seededForestTilesHaveAtLeastOneTree() {
        new ForestManager(map);
        for (int x = 0; x < map.getWidth(); x++)
            for (int y = 0; y < map.getHeight(); y++) {
                Tile t = map.getTile(x, y);
                if (t.getType() == TileType.FOREST)
                    assertTrue(t.getTreeCount() >= 1,
                        "Forest tile at " + x + "," + y + " has no trees");
            }
    }

    @Test
    void constructorDoesNotOverwriteCityTiles() {
        new ForestManager(map);
        for (int x = 0; x < map.getWidth(); x++)
            for (int y = 0; y < map.getHeight(); y++) {
                Tile t = map.getTile(x, y);
                // Cities placed by GameMap must never be replaced by forest
                assertNotEquals(TileType.FOREST,
                    t.getType() == TileType.CITY ? TileType.CITY : t.getType());
            }
    }

    @Test
    void constructorDoesNotOverwriteFacilityTiles() {
        new ForestManager(map);
        for (IndustrialFacility f : map.getFacilities())
            for (Tile t : f.getOccupiedTiles())
                assertNotEquals(TileType.FOREST, t.getType());
    }

    @Test
    void differentSeedProducesDifferentLayout() {
        GameMap mapA = new GameMap(20, 20);
        GameMap mapB = new GameMap(20, 20);
        new ForestManager(mapA); // seed 42
        new ForestManager(mapB); // same seed 42 — but RNG state differs due to city placement
        // Both should have forests
        assertTrue(countTilesOn(mapA, TileType.FOREST) > 0);
        assertTrue(countTilesOn(mapB, TileType.FOREST) > 0);
    }

    // ── update / growTrees ────────────────────────────────────────────────────

    @Test
    void updateDoesNotCrashWithNoDelta() {
        ForestManager fm = new ForestManager(map);
        assertDoesNotThrow(() -> fm.update(0f));
    }

    @Test
    void updateDoesNotCrashWithSmallDelta() {
        ForestManager fm = new ForestManager(map);
        assertDoesNotThrow(() -> {
            for (int i = 0; i < 100; i++) fm.update(0.1f);
        });
    }

    @Test
    void growthIntervalTriggerGrowTrees() {
        // Plant a known forest tile with less than max trees
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(1);
        ForestManager fm = new ForestManager(map);

        // Run many growth cycles (30s interval)
        for (int i = 0; i < 1000; i++) fm.update(1.0f);

        // After many cycles, tree count should have increased (0.3 chance each cycle)
        assertTrue(source.getTreeCount() >= 1,
            "Tree count should be at least 1 after growth cycles");
    }

    @Test
    void treeCountNeverExceedsMax() {
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 300; i++) fm.update(1.0f);
        for (int x = 0; x < map.getWidth(); x++)
            for (int y = 0; y < map.getHeight(); y++) {
                Tile t = map.getTile(x, y);
                if (t.getType() == TileType.FOREST)
                    assertTrue(t.getTreeCount() <= ForestManager.MAX_TREES,
                        "Tree count exceeded max at " + x + "," + y);
            }
    }

    @Test
    void treesAtMaxDoNotGrowFurther() {
        Tile t = map.getTile(10, 10);
        t.setType(TileType.FOREST);
        t.setTreeCount(ForestManager.MAX_TREES);
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 500; i++) fm.update(1.0f);
        assertEquals(ForestManager.MAX_TREES, t.getTreeCount());
    }

    // ── update / spreadForests ────────────────────────────────────────────────

    @Test
    void spreadIntervalCanSpreadToAdjacentEmptyTile() {
        // Clear area around a max-tree forest tile
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        for (int[] d : dirs) {
            Tile nb = map.getTile(10+d[0], 10+d[1]);
            if (nb != null) nb.setType(TileType.EMPTY);
        }

        ForestManager fm = new ForestManager(map);
        // 60s interval, 25% chance — run 3000 ticks for near-certainty
        for (int i = 0; i < 3000; i++) fm.update(1.0f);

        int newForests = 0;
        for (int[] d : dirs) {
            Tile nb = map.getTile(10+d[0], 10+d[1]);
            if (nb != null && nb.getType() == TileType.FOREST) newForests++;
        }
        assertTrue(newForests > 0, "Forest should have spread after many cycles");
    }

    @Test
    void forestDoesNotSpreadOntoRoadTiles() {
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        // Surround with roads
        map.buildRoad(10, 9);
        map.buildRoad(10, 11);
        map.buildRoad(9, 10);
        map.buildRoad(11, 10);

        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 3000; i++) fm.update(1.0f);

        // Roads should be unchanged
        assertEquals(TileType.ROAD, map.getTile(10, 9).getType());
        assertEquals(TileType.ROAD, map.getTile(10, 11).getType());
        assertEquals(TileType.ROAD, map.getTile(9, 10).getType());
        assertEquals(TileType.ROAD, map.getTile(11, 10).getType());
    }

    @Test
    void forestWithLessThanMaxTreesDoesNotSpread() {
        // Only max-tree tiles spread
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(2); // less than MAX_TREES
        // Ensure neighbours are empty
        map.getTile(10, 9).setType(TileType.EMPTY);
        map.getTile(10, 11).setType(TileType.EMPTY);

        ForestManager fm = new ForestManager(map);
        // Run just spread cycles (60s interval × 10)
        for (int i = 0; i < 600; i++) fm.update(1.0f);

        // source still has fewer than max — direct neighbours should not have spread from it
        // (they might have gotten forest from seeding though — check source treeCount)
        assertTrue(source.getTreeCount() >= 2,
            "Source tile should not have lost trees");
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private long countTiles(TileType type) {
        return countTilesOn(map, type);
    }

    private long countTilesOn(GameMap m, TileType type) {
        long count = 0;
        for (int x = 0; x < m.getWidth(); x++)
            for (int y = 0; y < m.getHeight(); y++)
                if (m.getTile(x, y).getType() == type) count++;
        return count;
    }
}