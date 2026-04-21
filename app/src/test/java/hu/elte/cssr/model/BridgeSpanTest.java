package hu.elte.cssr.model;
 
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BridgeSpanTest {
 
    private GameMap map;
 
    @BeforeEach
    void setUp() { map = new GameMap(25, 25); }
 
    @Test
    void woodenBridgeFitsOverNarrowWater() {
        // 2-tile water span — wooden (maxSpan=3) should fit
        map.getTile(10, 5).setType(TileType.WATER);
        map.getTile(11, 5).setType(TileType.WATER);
        assertTrue(map.canBuildBridge(10, 5, BridgeType.WOODEN));
    }
 
    @Test
    void woodenBridgeBlockedByWideWater() {
        // 5-tile water span — wooden (maxSpan=3) must fail
        for (int x = 8; x <= 12; x++) map.getTile(x, 5).setType(TileType.WATER);
        assertFalse(map.canBuildBridge(10, 5, BridgeType.WOODEN));
    }
 
    @Test
    void stoneBridgeFitsOverMediumSpan() {
        // 5-tile water span — stone (maxSpan=6) should fit
        for (int x = 8; x <= 12; x++) map.getTile(x, 5).setType(TileType.WATER);
        assertTrue(map.canBuildBridge(10, 5, BridgeType.STONE));
    }
 
    @Test
    void steelBridgeFitsOverWideSpan() {
        // 10-tile water span — steel (maxSpan=12) should fit
        for (int x = 5; x <= 14; x++) map.getTile(x, 5).setType(TileType.WATER);
        assertTrue(map.canBuildBridge(10, 5, BridgeType.STEEL));
    }
 
    @Test
    void cannotBuildBridgeOnNonWater() {
        assertFalse(map.canBuildBridge(5, 5, BridgeType.WOODEN));
    }
 
    @Test
    void cannotBuildBridgeOutOfBounds() {
        assertFalse(map.canBuildBridge(-1, 0, BridgeType.STONE));
    }
}