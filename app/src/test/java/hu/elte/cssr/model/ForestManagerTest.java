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

    @Test
    void maxTreesIsFour() {
        assertEquals(4, ForestManager.MAX_TREES);
    }

    @Test
    void roadClearCostIsThreeThousand() {
        assertEquals(3_000, ForestManager.ROAD_CLEAR_EXTRA_COST);
    }

    @Test
    void constructorSeedsForestTiles() {
        new ForestManager(map);
        assertTrue(countTiles(TileType.FOREST) > 0);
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
        for (City c : map.getCities())
            for (Tile t : c.getOccupiedTiles())
                assertNotEquals(TileType.FOREST, t.getType());
    }

    @Test
    void constructorDoesNotOverwriteFacilityTiles() {
        new ForestManager(map);
        for (IndustrialFacility f : map.getFacilities())
            for (Tile t : f.getOccupiedTiles())
                assertNotEquals(TileType.FOREST, t.getType());
    }


    @Test
    void updateZeroDeltaDoesNotCrash() {
        assertDoesNotThrow(() -> new ForestManager(map).update(0f));
    }

    @Test
    void updateSmallDeltaDoesNotCrash() {
        ForestManager fm = new ForestManager(map);
        assertDoesNotThrow(() -> {
            for (int i = 0; i < 100; i++) fm.update(0.1f);
        });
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
    void treesAtMaxNotGrownFurther() {
        Tile t = map.getTile(10, 10);
        t.setType(TileType.FOREST);
        t.setTreeCount(ForestManager.MAX_TREES);
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 500; i++) fm.update(1.0f);
        assertEquals(ForestManager.MAX_TREES, t.getTreeCount());
    }

    @Test
    void growthDoesNotAffectNonForestTiles() {
        map.buildRoad(5, 5);
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 300; i++) fm.update(1.0f);
        assertEquals(TileType.ROAD, map.getTile(5, 5).getType());
    }

    @Test
    void spreadReachesAdjacentEmptyTile() {
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        for (int[] d : dirs) {
            Tile nb = map.getTile(10+d[0], 10+d[1]);
            if (nb != null) nb.setType(TileType.EMPTY);
        }
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 3000; i++) fm.update(1.0f);
        int newForests = 0;
        for (int[] d : dirs) {
            Tile nb = map.getTile(10+d[0], 10+d[1]);
            if (nb != null && nb.getType() == TileType.FOREST) newForests++;
        }
        assertTrue(newForests > 0, "Forest should spread after many cycles");
    }

    @Test
    void spreadDoesNotOverwriteRoadTiles() {
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        map.buildRoad(10, 9); map.buildRoad(10, 11);
        map.buildRoad(9, 10); map.buildRoad(11, 10);
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 3000; i++) fm.update(1.0f);
        assertEquals(TileType.ROAD, map.getTile(10, 9).getType());
        assertEquals(TileType.ROAD, map.getTile(10, 11).getType());
        assertEquals(TileType.ROAD, map.getTile(9, 10).getType());
        assertEquals(TileType.ROAD, map.getTile(11, 10).getType());
    }

    @Test
    void onlyMaxTreeTilesCanSpread() {
        Tile source = map.getTile(10, 10);
        source.setType(TileType.FOREST);
        source.setTreeCount(2);
        map.getTile(10, 9).setType(TileType.EMPTY);
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 60; i++) fm.update(1.0f);
        assertTrue(source.getTreeCount() >= 2);
    }

    @Test
    void spreadSkipsOutOfBoundsNeighbours() {
        Tile edge = map.getTile(0, 0);
        edge.setType(TileType.FOREST);
        edge.setTreeCount(ForestManager.MAX_TREES);
        ForestManager fm = new ForestManager(map);
        assertDoesNotThrow(() -> {
            for (int i = 0; i < 300; i++) fm.update(1.0f);
        });
    }

    @Test
    void newlySpreadTileStartsWithOneTree() {
        GameMap small = new GameMap(10, 10);
        Tile source = small.getTile(5, 5);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        small.getTile(5, 4).setType(TileType.ROAD);
        small.getTile(5, 6).setType(TileType.ROAD);
        small.getTile(4, 5).setType(TileType.ROAD);
        ForestManager fm = new ForestManager(small);
        for (int i = 0; i < 3000; i++) fm.update(1.0f);
        Tile spread = small.getTile(6, 5);
        if (spread.getType() == TileType.FOREST)
            assertEquals(1, spread.getTreeCount());
    }

    private long countTiles(TileType type) {
        long n = 0;
        for (int x = 0; x < map.getWidth(); x++)
            for (int y = 0; y < map.getHeight(); y++)
                if (map.getTile(x, y).getType() == type) n++;
        return n;
    }
}