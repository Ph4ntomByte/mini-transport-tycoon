package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TileTest {

    @Test
    void coordinatesAreStoredCorrectly() {
        Tile t = new Tile(3, 7);
        assertEquals(3, t.getX());
        assertEquals(7, t.getY());
    }

    @Test
    void defaultTypeIsEmpty() {
        assertEquals(TileType.EMPTY, new Tile(0, 0).getType());
    }

    @Test
    void typeCanBeChanged() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.ROAD);
        assertEquals(TileType.ROAD, t.getType());
    }

    @Test
    void defaultHasNoStop() {
        assertFalse(new Tile(0, 0).hasStop());
    }

    @Test
    void stopCanBeSet() {
        Tile t = new Tile(0, 0);
        t.setStop(true);
        assertTrue(t.hasStop());
    }

    @Test
    void defaultTreeCountIsZero() {
        assertEquals(0, new Tile(0, 0).getTreeCount());
    }

    @Test
    void treeCountClampedToMax4() {
        Tile t = new Tile(0, 0);
        t.setTreeCount(10);
        assertEquals(4, t.getTreeCount());
    }

    @Test
    void treeCountClampedToMin0() {
        Tile t = new Tile(0, 0);
        t.setTreeCount(-5);
        assertEquals(0, t.getTreeCount());
    }

    @Test
    void defaultBridgeTypeIsNull() {
        assertNull(new Tile(0, 0).getBridgeType());
    }

    @Test
    void bridgeTypeCanBeSet() {
        Tile t = new Tile(0, 0);
        t.setBridgeType(BridgeType.STONE);
        assertEquals(BridgeType.STONE, t.getBridgeType());
    }

    @Test
    void waterTileIsNotPassable() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.WATER);
        assertFalse(t.isPassable());
    }

    @Test
    void roadTileIsPassable() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.ROAD);
        assertTrue(t.isPassable());
        assertTrue(t.isRoad());
    }

    @Test
    void isPassableReturnsFalseForWater() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.WATER);
        assertFalse(t.isPassable());
    }
 
    @Test
    void isPassableReturnsTrueForRoad() {
        Tile t = new Tile(0, 0);
        t.setType(TileType.ROAD);
        assertTrue(t.isPassable());
    }
 
    @Test
    void isPassableReturnsTrueForEmpty() {
        assertTrue(new Tile(0, 0).isPassable());
    }
 
    @Test
    void isRoadReturnsTrueOnlyForRoad() {
        Tile t = new Tile(0, 0);
        assertFalse(t.isRoad());
        t.setType(TileType.ROAD);
        assertTrue(t.isRoad());
        t.setType(TileType.CITY);
        assertFalse(t.isRoad());
    }
 
    @Test
    void treeCountClampedAtBothEnds() {
        Tile t = new Tile(0, 0);
        t.setTreeCount(-10);
        assertEquals(0, t.getTreeCount());
        t.setTreeCount(100);
        assertEquals(4, t.getTreeCount());
    }
 
    @Test
    void hasStopDefaultsFalseCanBeSet() {
        Tile t = new Tile(0, 0);
        assertFalse(t.hasStop());
        t.setStop(true);
        assertTrue(t.hasStop());
        t.setStop(false);
        assertFalse(t.hasStop());
    }
 
    @Test
    void bridgeTypeNullByDefault() {
        assertNull(new Tile(0, 0).getBridgeType());
    }
 
    @Test
    void allTileTypesArePassableExceptWater() {
        for (TileType type : TileType.values()) {
            Tile t = new Tile(0, 0);
            t.setType(type);
            if (type == TileType.WATER) assertFalse(t.isPassable());
            else                        assertTrue(t.isPassable());
        }
    }
}
