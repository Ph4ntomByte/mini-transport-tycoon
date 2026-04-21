package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GamePathfinderTest {

    private GameMap map;
    private GamePathfinder pathfinder;

    @BeforeEach
    void setUp() {
        map = new GameMap(20, 20);
        pathfinder = new GamePathfinder(map);
    }

    @Test
    void returnsNullIfInputsNull() {
        assertNull(pathfinder.findPath(null, null));
    }

    @Test
    void returnsSingleTileIfSame() {
        Tile tile = map.getTile(5, 5);

        List<Tile> path = pathfinder.findPath(tile, tile);

        assertNotNull(path);
        assertEquals(1, path.size());
        assertEquals(tile, path.get(0));
    }

    @Test
    void findsStraightRoadPath() {
        // build connected road line
        for (int x = 1; x <= 4; x++) {
            map.buildRoad(x, 1);
        }

        Tile start = map.getTile(1, 1);
        Tile end = map.getTile(4, 1);

        List<Tile> path = pathfinder.findPath(start, end);

        assertNotNull(path);
        assertEquals(4, path.size());
    }

    @Test
    void returnsNullIfDisconnected() {
        map.buildRoad(1, 1);
        map.buildRoad(10, 10);

        Tile start = map.getTile(1, 1);
        Tile end = map.getTile(10, 10);

        assertNull(pathfinder.findPath(start, end));
    }



}