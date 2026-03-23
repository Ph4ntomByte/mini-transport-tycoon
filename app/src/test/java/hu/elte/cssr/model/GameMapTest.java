package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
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

    @Test
    void buildRoadCreatesRoadObject() {
        map.buildRoad(0, 0);
        assertNotNull(map.getRoad(map.getTile(0, 0)));
    }

    @Test
    void adjacentRoadsAreConnected() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        Road r1 = map.getRoad(map.getTile(0, 0));
        Road r2 = map.getRoad(map.getTile(1, 0));
        assertEquals(r2, r1.getConnection(Direction.EAST));
        assertEquals(r1, r2.getConnection(Direction.WEST));
    }

    @Test
    void findPathReturnsCorrectPath() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        map.buildRoad(2, 0);
        List<Tile> path = map.findPath(map.getTile(0, 0), map.getTile(2, 0));
        assertNotNull(path);
        assertEquals(3, path.size());
        assertEquals(map.getTile(0, 0), path.get(0));
        assertEquals(map.getTile(2, 0), path.get(2));
    }

    @Test
    void findPathReturnsNullWhenNoConnection() {
        map.buildRoad(0, 0);
        map.buildRoad(5, 5);
        assertNull(map.findPath(map.getTile(0, 0), map.getTile(5, 5)));
    }

    @Test
    void buildStopOnRoadTile() {
        map.buildRoad(0, 0);
        Stop stop = map.buildStop(0, 0);
        assertNotNull(stop);
        assertEquals(TileType.STOP, map.getTile(0, 0).getType());
        assertEquals(1, map.getStops().size());
    }

    @Test
    void cannotBuildStopOnEmptyTile() {
        assertNull(map.buildStop(0, 0));
    }

    @Test
    void createRouteFromStops() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        Stop s1 = map.buildStop(0, 0);
        Stop s2 = map.buildStop(1, 0);
        Route route = map.createRoute(List.of(s1, s2));
        assertNotNull(route);
        assertEquals(2, route.getStops().size());
    }

    @Test
    void pathfindingWorksThroughStopTiles() {
        map.buildRoad(0, 0);
        map.buildRoad(1, 0);
        map.buildRoad(2, 0);
        map.buildStop(1, 0);
        List<Tile> path = map.findPath(map.getTile(0, 0), map.getTile(2, 0));
        assertNotNull(path);
        assertEquals(3, path.size());
    }
}