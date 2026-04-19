package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class TrafficLightTest {
 
    private TrafficLight tl;
    private GameMap map;
 
    @BeforeEach
    void setUp() {
        Tile tile = new Tile(5, 5);
        // Two phases: NORTH (covers NORTH+SOUTH) and EAST (covers EAST+WEST)
        tl = new TrafficLight(tile, List.of(Direction.NORTH, Direction.EAST));
                map = new GameMap(20, 20);
        // Build a 3-way intersection at (8,8):
        // roads from WEST, EAST, NORTH
        map.buildRoad(8, 8);
        map.buildRoad(7, 8); // WEST
        map.buildRoad(9, 8); // EAST
        map.buildRoad(8, 7); // NORTH  → 3-way = intersection
    }
 
    @Test
    void initialPhaseIsFirstDirection() {
        // First phase is NORTH — NORTH and SOUTH should be green
        assertTrue(tl.isGreen(Direction.NORTH));
        assertTrue(tl.isGreen(Direction.SOUTH)); // opposite of NORTH
    }
 
    @Test
    void initialPhaseBlocksOtherDirections() {
        // EAST and WEST should be red during NORTH phase
        assertFalse(tl.isGreen(Direction.EAST));
        assertFalse(tl.isGreen(Direction.WEST));
    }
 
    @Test
    void getCurrentGreenDirectionReturnsFirstPhase() {
        assertEquals(Direction.NORTH, tl.getCurrentGreenDirection());
    }
 
    @Test
    void updateSwitchesPhasAfterDefaultDuration() {
        // Default green duration is 5s — update past it
        tl.update(6.0f);
        assertEquals(Direction.EAST, tl.getCurrentGreenDirection());
        assertTrue(tl.isGreen(Direction.EAST));
        assertTrue(tl.isGreen(Direction.WEST));
    }
 
    @Test
    void updateWrapsAroundAfterAllPhases() {
        // Implementation advances one phase per update() call.
        // Call update multiple times in small steps to simulate full cycle.
        // Phase 0 (NORTH): 5s, Phase 1 (EAST): 5s, total 10s = back to NORTH
        for (int i = 0; i < 11; i++) tl.update(1.0f);
        assertEquals(Direction.NORTH, tl.getCurrentGreenDirection());
    }
 
    @Test
    void setGreenDurationChangesPhaseLength() {
        tl.setGreenDuration(Direction.NORTH, 10.0f);
        assertEquals(10.0f, tl.getGreenDuration(Direction.NORTH), 0.001f);
        // After 8s (less than new 10s duration) should still be NORTH
        tl.update(8.0f);
        assertEquals(Direction.NORTH, tl.getCurrentGreenDirection());
    }
 
    @Test
    void setGreenDurationClampsToMinimum() {
        tl.setGreenDuration(Direction.NORTH, 0.1f); // below min of 1s
        assertEquals(1.0f, tl.getGreenDuration(Direction.NORTH), 0.001f);
    }
 
    @Test
    void setGreenDurationClampsToMaximum() {
        tl.setGreenDuration(Direction.NORTH, 999f); // above max of 30s
        assertEquals(30.0f, tl.getGreenDuration(Direction.NORTH), 0.001f);
    }
 
    @Test
    void getActiveDirectionsReturnsPhases() {
        List<Direction> dirs = tl.getActiveDirections();
        assertEquals(2, dirs.size());
        assertTrue(dirs.contains(Direction.NORTH));
        assertTrue(dirs.contains(Direction.EAST));
    }
 
    @Test
    void getTileReturnsCorrectTile() {
        assertEquals(5, tl.getTile().getX());
        assertEquals(5, tl.getTile().getY());
    }
 
    @Test
    void emptyDirectionsAlwaysGreen() {
        TrafficLight empty = new TrafficLight(new Tile(0, 0), List.of());
        // No phases — isGreen should always return true (no restriction)
        assertTrue(empty.isGreen(Direction.NORTH));
        assertTrue(empty.isGreen(Direction.EAST));
        assertNull(empty.getCurrentGreenDirection());
    }
 
    @Test
    void singlePhaseTrafficLight() {
        TrafficLight single = new TrafficLight(new Tile(0, 0), List.of(Direction.EAST));
        assertTrue(single.isGreen(Direction.EAST));
        assertTrue(single.isGreen(Direction.WEST)); // opposite always green with same phase
        assertFalse(single.isGreen(Direction.NORTH));
        // After update, wraps back to EAST (only one phase)
        single.update(10.0f);
        assertEquals(Direction.EAST, single.getCurrentGreenDirection());
    }

    @Test
    void canPlaceTrafficLightAtIntersection() {
        assertTrue(map.isIntersection(8, 8));
        assertTrue(map.canPlaceTrafficLight(8, 8));
    }

    @Test
    void cannotPlaceTrafficLightOnNonRoad() {
        assertFalse(map.canPlaceTrafficLight(5, 5)); // empty tile
    }

    @Test
    void cannotPlaceTrafficLightOutOfBounds() {
        assertFalse(map.canPlaceTrafficLight(-1, 0));
        assertFalse(map.canPlaceTrafficLight(0, -1));
    }

    @Test
    void placeTrafficLightSucceeds() {
        assertTrue(map.placeTrafficLight(8, 8));
        assertTrue(map.getTile(8, 8).hasTrafficLight());
        assertNotNull(map.getTile(8, 8).getTrafficLight());
        assertEquals(1, map.getTrafficLights().size());
    }

    @Test
    void cannotPlaceSecondTrafficLightOnSameTile() {
        map.placeTrafficLight(8, 8);
        assertFalse(map.canPlaceTrafficLight(8, 8));
        assertFalse(map.placeTrafficLight(8, 8));
        assertEquals(1, map.getTrafficLights().size());
    }

    @Test
    void removeTrafficLightClearsTile() {
        map.placeTrafficLight(8, 8);
        assertTrue(map.removeTrafficLight(8, 8));
        assertFalse(map.getTile(8, 8).hasTrafficLight());
        assertNull(map.getTile(8, 8).getTrafficLight());
        assertEquals(0, map.getTrafficLights().size());
    }

    @Test
    void removeTrafficLightReturnsFalseWhenNonePresent() {
        assertFalse(map.removeTrafficLight(8, 8));
    }

    @Test
    void removeTrafficLightReturnsFalseOutOfBounds() {
        assertFalse(map.removeTrafficLight(-1, 0));
    }

    @Test
    void placedTrafficLightHasCorrectPhases() {
        map.placeTrafficLight(8, 8);
        TrafficLight tl = map.getTile(8, 8).getTrafficLight();
        assertNotNull(tl);
        // Phases should not contain both a direction AND its opposite
        List<Direction> phases = tl.getActiveDirections();
        for (Direction d : phases) {
            assertFalse(phases.contains(d.opposite()),
                "Phases should not contain both a direction and its opposite: " + d);
        }
    }

    @Test
    void updateTrafficLightsAdvancesPhases() {
        map.placeTrafficLight(8, 8);
        TrafficLight tl = map.getTile(8, 8).getTrafficLight();
        Direction before = tl.getCurrentGreenDirection();
        // Advance past default 5s duration
        map.updateTrafficLights(6.0f);
        // Phase should have changed (unless only one phase)
        if (tl.getActiveDirections().size() > 1) {
            assertNotEquals(before, tl.getCurrentGreenDirection());
        }
    }

    @Test
    void fourWayIntersectionIsDetectedCorrectly() {
        map.buildRoad(8, 9); // add SOUTH to make 4-way
        assertTrue(map.isIntersection(8, 8));
    }
}