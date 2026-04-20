package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple list manager for {@link City} instances.
 * Note: GameController accesses cities directly via {@code GameMap.getCities()};
 * this class exists for potential future use.
 */
public class CityManager implements java.io.Serializable {
    private final List<City> cities;

    public CityManager() {
        this.cities = new ArrayList<>();
    }

    public void addCity(City city) {
        if (!cities.contains(city)) {
            cities.add(city);
        }
    }

    public void removeCity(City city) {
        cities.remove(city);
    }

    public List<City> getCities() {
        return cities;
    }

    public void updateAll(float deltaTime, GameMap gameMap) {
        for (City city : cities) {
            city.update(deltaTime, gameMap);
        }
    }

    public void processCityGrowth() {
        for (City city : cities) {
            if (city.getDeliveryCount() > 10) {
                city.grow();
            }
        }
    }
}
