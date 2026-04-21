package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class CityManagerTest {

    private CityManager manager;

    @BeforeEach
    void setUp() {
        manager = new CityManager();
    }

    @Test
    void startsEmpty() {
        assertTrue(manager.getCities().isEmpty());
    }

    @Test
    void addCityIncreasesCount() {
        manager.addCity(new City("A", 100));
        assertEquals(1, manager.getCities().size());
    }

    @Test
    void addSameCityTwiceDoesNotDuplicate() {
        City c = new City("A", 100);
        manager.addCity(c);
        manager.addCity(c);
        assertEquals(1, manager.getCities().size());
    }

    @Test
    void removeCity() {
        City c = new City("A", 100);
        manager.addCity(c);
        manager.removeCity(c);
        assertTrue(manager.getCities().isEmpty());
    }

    @Test
    void updateAllDoesNotCrash() {
        manager.addCity(new City("A", 100));
        manager.addCity(new City("B", 200));
        assertDoesNotThrow(() -> manager.updateAll(1.0f, null));
    }

    @Test
    void processCityGrowthGrowsCitiesWithManyDeliveries() {
        City rich = new City("Rich", 500);
        for (int i = 0; i < 11; i++) rich.receiveDelivery(GoodsType.WOOD, 1);
        int sizeBefore = rich.getSize();
        manager.addCity(rich);
        manager.processCityGrowth();
        assertEquals(sizeBefore + 1, rich.getSize());
    }

    @Test
    void processCityGrowthDoesNotGrowPoorCities() {
        City poor = new City("Poor", 100);
        int sizeBefore = poor.getSize();
        manager.addCity(poor);
        manager.processCityGrowth();
        assertEquals(sizeBefore, poor.getSize());
    }
}