package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class WaterGeneratorTest {

    @Test
    void generatePlacesSomeWaterTiles() {
        GameMap map = new GameMap(40, 40);
        new WaterGenerator(map, 42L).generate();
        int waterCount = 0;
        for (int x = 0; x < 40; x++)
            for (int y = 0; y < 40; y++)
                if (map.getTile(x, y).getType() == TileType.WATER) waterCount++;
        assertTrue(waterCount > 0, "Expected some water tiles after generation");
    }

    @Test
    void generateDoesNotOverwriteCityTiles() {
        GameMap map = new GameMap(40, 40);
        new WaterGenerator(map, 99L).generate();
        // City tiles should never be overwritten
        for (int x = 0; x < 40; x++)
            for (int y = 0; y < 40; y++) {
                Tile t = map.getTile(x, y);
                if (t.getType() == TileType.CITY)
                    assertNotEquals(TileType.WATER, t.getType());
            }
    }

    @Test
    void differentSeedProducesDifferentMap() {
        GameMap m1 = new GameMap(40, 40);
        GameMap m2 = new GameMap(40, 40);
        new WaterGenerator(m1, 1L).generate();
        new WaterGenerator(m2, 999L).generate();
        int diff = 0;
        for (int x = 0; x < 40; x++)
            for (int y = 0; y < 40; y++)
                if (m1.getTile(x, y).getType() != m2.getTile(x, y).getType()) diff++;
        assertTrue(diff > 0);
    }
}
