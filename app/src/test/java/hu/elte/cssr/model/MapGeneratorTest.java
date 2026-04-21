package hu.elte.cssr.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MapGeneratorTest {

    @Test
    void generatesBasicContentOnSmallMap() {
        GameMap map = new GameMap(50, 50);
        MapGenerator generator = new MapGenerator(map);

        generator.generate();

        // corner cities should exist
        assertFalse(map.getCities().isEmpty());
        assertTrue(map.getCities().size() >= 4);

        // facilities should exist
        assertFalse(map.getFacilities().isEmpty());
    }

    @Test
    void generatesExtraContentOnMediumMap() {
        GameMap map = new GameMap(80, 80); // >= 70
        MapGenerator generator = new MapGenerator(map);

        generator.generate();

        // more than just 4 cities
        assertTrue(map.getCities().size() >= 6);
        assertTrue(map.getFacilities().size() >= 4);
    }

    @Test
    void generatesEvenMoreOnLargeMap() {
        GameMap map = new GameMap(120, 120); // >= 110
        MapGenerator generator = new MapGenerator(map);

        generator.generate();

        assertTrue(map.getCities().size() >= 7);
        assertTrue(map.getFacilities().size() >= 5);
    }

    @Test
    void doesNotCrashOnTinyMap() {
        GameMap map = new GameMap(10, 10);
        MapGenerator generator = new MapGenerator(map);

        assertDoesNotThrow(generator::generate);
    }
}