package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GameMapTest {

    private GameMap map;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
    }

    @Test
    void inBoundsReturnsTrueForValidCoords() {
        assertTrue(map.inBounds(0, 0));
        assertTrue(map.inBounds(19, 19));
        assertTrue(map.inBounds(10, 10));
    }

    @Test
    void inBoundsReturnsFalseForOutOfRange() {
        assertFalse(map.inBounds(-1, 0));
        assertFalse(map.inBounds(0, 20));
        assertFalse(map.inBounds(20, 20));
    }

    @Test
    void getTileReturnsNullOutOfBounds() {
        assertNull(map.getTile(-1, 0));
        assertNull(map.getTile(0, -1));
        assertNull(map.getTile(20, 0));
    }

    @Test
    void getTileReturnsCorrectTile() {
        Tile t = map.getTile(5, 5);
        assertNotNull(t);
        assertEquals(5, t.getX());
        assertEquals(5, t.getY());
    }

    @Test
    void dimensionsAreCorrect() {
        assertEquals(20, map.getWidth());
        assertEquals(20, map.getHeight());
    }

    // ── Road ──────────────────────────────────────────────────────────────────

    @Test
    void canBuildRoadOnEmptyTile() {
        assertTrue(map.canBuildRoad(5, 5));
    }

    @Test
    void canNotBuildRoadOnCityTile() {
        // Cities are pre-placed — check a known city tile
        // GameMap places city at (2,2) by default
        assertFalse(map.canBuildRoad(2, 2));
    }

    @Test
    void buildRoadChangesType() {
        map.buildRoad(5, 5);
        assertEquals(TileType.ROAD, map.getTile(5, 5).getType());
    }

    @Test
    void buildRoadConnectsToAdjacentRoad() {
        map.buildRoad(5, 5);
        map.buildRoad(6, 5);
        Road r1 = map.getRoad(map.getTile(5, 5));
        Road r2 = map.getRoad(map.getTile(6, 5));
        assertNotNull(r1);
        assertNotNull(r2);
        assertEquals(r2, r1.getConnection(Direction.EAST));
        assertEquals(r1, r2.getConnection(Direction.WEST));
    }

    @Test
    void canDemolishRoadWithNoStop() {
        map.buildRoad(5, 5);
        assertTrue(map.canDemolishRoad(5, 5));
    }

    @Test
    void demolishRoadRestoresTileToEmpty() {
        map.buildRoad(5, 5);
        map.demolishRoad(5, 5);
        assertEquals(TileType.EMPTY, map.getTile(5, 5).getType());
    }

    @Test
    void canNotDemolishRoadWithStop() {
        map.buildRoad(5, 5);
        map.placeStop(5, 5);
        assertFalse(map.canDemolishRoad(5, 5));
    }

    // ── Stops ─────────────────────────────────────────────────────────────────

    @Test
    void canPlaceStopOnRoad() {
        map.buildRoad(5, 5);
        assertTrue(map.canPlaceStop(5, 5));
    }

    @Test
    void canNotPlaceStopOnNonRoad() {
        assertFalse(map.canPlaceStop(5, 5));
    }

    @Test
    void placeStopMarksTileAndAddsToList() {
        map.buildRoad(5, 5);
        map.placeStop(5, 5);
        assertTrue(map.getTile(5, 5).hasStop());
        assertNotNull(map.getStopAt(5, 5));
        assertEquals(1, map.getStops().size());
    }

    @Test
    void canNotPlaceTwoStopsOnSameTile() {
        map.buildRoad(5, 5);
        map.placeStop(5, 5);
        assertFalse(map.canPlaceStop(5, 5));
    }

    @Test
    void removeStopClearsTileAndList() {
        map.buildRoad(5, 5);
        map.placeStop(5, 5);
        map.removeStop(5, 5);
        assertFalse(map.getTile(5, 5).hasStop());
        assertNull(map.getStopAt(5, 5));
        assertEquals(0, map.getStops().size());
    }

    @Test
    void getStopAtReturnsNullWhenNoStop() {
        map.buildRoad(5, 5);
        assertNull(map.getStopAt(5, 5));
    }

    // ── Pathfinding ───────────────────────────────────────────────────────────

    @Test
    void findPathOnStraightRoad() {
        for (int x = 5; x <= 8; x++) map.buildRoad(x, 5);
        Tile from = map.getTile(5, 5);
        Tile to   = map.getTile(8, 5);
        List<Tile> path = map.findPath(from, to);
        assertNotNull(path);
        assertEquals(from, path.get(0));
        assertEquals(to,   path.get(path.size() - 1));
    }

    @Test
    void findPathReturnsNullWhenNoConnection() {
        map.buildRoad(5, 5);
        map.buildRoad(10, 10);
        List<Tile> path = map.findPath(map.getTile(5, 5), map.getTile(10, 10));
        assertNull(path);
    }

    @Test
    void findPathSameStartAndEnd() {
        map.buildRoad(5, 5);
        Tile t = map.getTile(5, 5);
        List<Tile> path = map.findPath(t, t);
        assertNotNull(path);
        assertEquals(1, path.size());
    }

    @Test
    void findPathNullInputReturnsNull() {
        assertNull(map.findPath(null, map.getTile(5, 5)));
        assertNull(map.findPath(map.getTile(5, 5), null));
    }

    @Test
    void findPathThroughCorner() {
        for (int x = 5; x <= 8; x++) map.buildRoad(x, 5);
        for (int y = 5; y <= 8; y++) map.buildRoad(8, y);
        List<Tile> path = map.findPath(map.getTile(5, 5), map.getTile(8, 8));
        assertNotNull(path);
        assertTrue(path.size() >= 7);
    }

    // ── Routes ────────────────────────────────────────────────────────────────

    @Test
    void createRouteWithConnectedStops() {
        for (int x = 5; x <= 9; x++) map.buildRoad(x, 5);
        map.placeStop(5, 5);
        map.placeStop(9, 5);
        Stop s1 = map.getStopAt(5, 5);
        Stop s2 = map.getStopAt(9, 5);
        Route r = map.createRoute(List.of(s1, s2));
        assertNotNull(r);
        assertEquals(1, map.getRoutes().size());
    }

    @Test
    void createRouteFailsWhenStopsNotConnected() {
        map.buildRoad(5, 5);
        map.buildRoad(15, 15);
        map.placeStop(5, 5);
        map.placeStop(15, 15);
        Route r = map.createRoute(List.of(map.getStopAt(5, 5), map.getStopAt(15, 15)));
        assertNull(r);
    }

    @Test
    void createRouteFailsWithLessThanTwoStops() {
        map.buildRoad(5, 5);
        map.placeStop(5, 5);
        assertNull(map.createRoute(List.of(map.getStopAt(5, 5))));
        assertNull(map.createRoute(null));
    }

    @Test
    void removeRouteDeletesFromList() {
        for (int x = 5; x <= 9; x++) map.buildRoad(x, 5);
        map.placeStop(5, 5);
        map.placeStop(9, 5);
        Route r = map.createRoute(List.of(map.getStopAt(5, 5), map.getStopAt(9, 5)));
        map.removeRoute(r);
        assertEquals(0, map.getRoutes().size());
    }

    // ── Bridges ───────────────────────────────────────────────────────────────

    @Test
    void canBuildBridgeOnWaterTile() {
        map.getTile(5, 5).setType(TileType.WATER);
        assertTrue(map.canBuildBridge(5, 5, BridgeType.WOODEN));
    }

    @Test
    void canNotBuildBridgeOnNonWater() {
        assertFalse(map.canBuildBridge(5, 5, BridgeType.WOODEN));
    }

    @Test
    void buildBridgeChangesTileType() {
        map.getTile(5, 5).setType(TileType.WATER);
        map.buildBridge(5, 5, BridgeType.STONE);
        assertEquals(TileType.BRIDGE, map.getTile(5, 5).getType());
        assertEquals(BridgeType.STONE, map.getTile(5, 5).getBridgeType());
    }

    @Test
    void bridgeConnectsToAdjacentRoad() {
        map.buildRoad(4, 5);
        map.getTile(5, 5).setType(TileType.WATER);
        map.buildBridge(5, 5, BridgeType.WOODEN);
        Road roadTile = map.getRoad(map.getTile(4, 5));
        assertNotNull(roadTile.getConnection(Direction.EAST));
    }

    // ── Garage ────────────────────────────────────────────────────────────────

    @Test
    void canPlaceGarageAdjacentToRoad() {
        map.buildRoad(5, 5);
        assertTrue(map.canPlaceGarage(5, 6));
    }

    @Test
    void canNotPlaceGarageWithNoAdjacentRoad() {
        assertFalse(map.canPlaceGarage(10, 10));
    }

    @Test
    void placeGarageChangesType() {
        map.buildRoad(5, 5);
        map.placeGarage(5, 6);
        assertEquals(TileType.GARAGE, map.getTile(5, 6).getType());
    }

    @Test
    void garageIsRetrievable() {
        map.buildRoad(5, 5);
        map.placeGarage(5, 6);
        assertNotNull(map.getGarageAt(5, 6));
        assertEquals(1, map.getGarages().size());
    }
}
