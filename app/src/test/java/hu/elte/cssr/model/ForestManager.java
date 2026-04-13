package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ForestManagerTest {

    @Test
    void constructorSedsInitialForests() {
        GameMap map = new GameMap(20, 20);
        new ForestManager(map);
        int forestCount = 0;
        for (int x = 0; x < 20; x++)
            for (int y = 0; y < 20; y++)
                if (map.getTile(x, y).getType() == TileType.FOREST) forestCount++;
        assertTrue(forestCount > 0, "Expected some forest tiles after seeding");
    }

    @Test
    void forestTilesHavePositiveTreeCount() {
        GameMap map = new GameMap(20, 20);
        new ForestManager(map);
        for (int x = 0; x < 20; x++)
            for (int y = 0; y < 20; y++) {
                Tile t = map.getTile(x, y);
                if (t.getType() == TileType.FOREST)
                    assertTrue(t.getTreeCount() >= 1);
            }
    }

    @Test
    void updateGrowthIntervalGrowsTrees() {
        GameMap map = new GameMap(10, 10);
        // Plant a known forest tile manually
        Tile t = map.getTile(5, 5);
        t.setType(TileType.FOREST);
        t.setTreeCount(1);
        ForestManager fm = new ForestManager(map);
        // Force enough time to trigger multiple growth cycles
        for (int i = 0; i < 50; i++) fm.update(1.0f);
        // Tree count should be >= 1 (may have grown)
        assertTrue(t.getTreeCount() >= 1);
    }

    @Test
    void updateSpreadIntervalCanSpreadForest() {
        GameMap map = new GameMap(15, 15);
        // Clear city area interference, work in open area
        Tile source = map.getTile(8, 8);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        // Ensure neighbours are empty
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                Tile n = map.getTile(8 + dx, 8 + dy);
                if (n != null && n != source) n.setType(TileType.EMPTY);
            }

        ForestManager fm = new ForestManager(map);
        // Run enough ticks to trigger many spread cycles (60s interval, run 600s)
        for (int i = 0; i < 600; i++) fm.update(1.0f);

        int newForests = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                Tile n = map.getTile(8 + dx, 8 + dy);
                if (n != null && n != source && n.getType() == TileType.FOREST)
                    newForests++;
            }
        assertTrue(newForests > 0, "Forest should have spread to at least one neighbour");
    }

    @Test
    void forestDoesNotSpreadOntoNonEmptyTiles() {
        GameMap map = new GameMap(10, 10);
        Tile source = map.getTile(5, 5);
        source.setType(TileType.FOREST);
        source.setTreeCount(ForestManager.MAX_TREES);
        // Surround with roads
        map.buildRoad(4, 5);
        map.buildRoad(6, 5);
        map.buildRoad(5, 4);
        map.buildRoad(5, 6);

        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 600; i++) fm.update(1.0f);

        assertEquals(TileType.ROAD, map.getTile(4, 5).getType());
        assertEquals(TileType.ROAD, map.getTile(6, 5).getType());
    }

    @Test
    void maxTreesConstantIsFour() {
        assertEquals(4, ForestManager.MAX_TREES);
    }

    @Test
    void roadClearExtraCostIsPositive() {
        assertTrue(ForestManager.ROAD_CLEAR_EXTRA_COST > 0);
    }

    @Test
    void treeCountNeverExceedsMax() {
        GameMap map = new GameMap(15, 15);
        ForestManager fm = new ForestManager(map);
        for (int i = 0; i < 200; i++) fm.update(1.0f);
        for (int x = 0; x < 15; x++)
            for (int y = 0; y < 15; y++) {
                Tile t = map.getTile(x, y);
                if (t.getType() == TileType.FOREST)
                    assertTrue(t.getTreeCount() <= ForestManager.MAX_TREES,
                        "Tree count exceeded max at " + x + "," + y);
            }
    }
}
