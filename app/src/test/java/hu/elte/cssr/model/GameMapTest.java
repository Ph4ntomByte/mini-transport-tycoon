package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameMapTest {
    private GameMap map;

    @BeforeEach
    void setUp() { map = new GameMap(20, 20); }

    @Test
    void tilesInitializedCorrectly() {
        assertNotNull(map.getTile(0, 0));
    }

    @Test
    void outOfBoundsReturnsNull() {
        assertNull(map.getTile(-1, 0));
        assertNull(map.getTile(99, 99));
    }

    @Test
    void emptyTileCanHaveRoadBuilt() {
        map.getTile(0, 0).setType(TileType.EMPTY);
        assertTrue(map.canBuildRoad(0, 0));
    }

    @Test
    void cityTileBlocksRoadConstruction() {
        assertFalse(map.canBuildRoad(2, 2));
    }

    @Test
    void buildRoadChangesType() {
        map.buildRoad(0, 0);
        assertEquals(TileType.ROAD, map.getTile(0, 0).getType());
    }

    @Test
    void facilityTileBlocksRoadConstruction() {
        assertFalse(map.canBuildRoad(6, 6));
    }
}