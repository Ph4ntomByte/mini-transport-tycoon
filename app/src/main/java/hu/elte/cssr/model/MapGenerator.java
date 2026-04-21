package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Places cities and industrial facilities on a newly created {@link GameMap},
 * scaling content density to the map's width (Small / Medium / Large).
 */
class MapGenerator {

    private final GameMap map;

    MapGenerator(GameMap map) {
        this.map = map;
    }

    /**
     * Populates the map with corner cities, a core production chain, and (for larger maps)
     * additional cities and facilities.
     */
    void generate() {
        int w = map.getWidth(), h = map.getHeight();

        // Corner cities — all sizes
        tryCity(2,   2,   3, 3, "Northville", 500);
        tryCity(w-6, 2,   3, 3, "Eastburg",   750);
        tryCity(2,   h-6, 3, 3, "Southton",   600);
        tryCity(w-6, h-6, 3, 3, "Farfield",   550);

        // Core 2-step chain — all sizes
        tryFacility(w/4,     h/2-1, 2, 2, "Iron Mine",   GoodsType.IRON_ORE,
                    new ArrayList<>(), 100, 5, 0);
        tryFacility(w*3/4-2, h/2-1, 2, 2, "Steel Works", GoodsType.STEEL,
                    Arrays.asList(GoodsType.IRON_ORE), 80, 3, 1);

        if (w >= 70) {
            tryCity(w/2-2, 2,   3, 3, "Midville",  620);
            tryCity(w/2-2, h-6, 3, 3, "Centerton", 580);
            tryFacility(w/4,     h/4,     2, 2, "Coal Mine",   GoodsType.COAL,
                        new ArrayList<>(), 100, 4, 0);
            tryFacility(w*3/4-2, h*3/4-2, 2, 2, "Lumber Camp", GoodsType.WOOD,
                        new ArrayList<>(), 100, 4, 0);
        }

        if (w >= 110) {
            tryCity(2,     h/2-2, 3, 3, "Westgate", 690);
            tryCity(w-6,   h/2-2, 3, 3, "Eastgate", 710);
            tryCity(w/2-2, h/2-2, 3, 3, "Midland",  800);
            tryFacility(w/2,  h/4,     2, 2, "Paper Mill",  GoodsType.PAPER,
                        Arrays.asList(GoodsType.WOOD), 80, 3, 1);
            tryFacility(w/4,  h*3/4-2, 2, 2, "Iron Mine 2", GoodsType.IRON_ORE,
                        new ArrayList<>(), 100, 5, 0);
        }
    }

    private void tryCity(int x, int y, int w, int h, String name, int population) {
        if (map.isFreeArea(x, y, w, h)) map.placeCity(x, y, w, h, name, population);
    }

    private void tryFacility(int x, int y, int w, int h, String name,
                              GoodsType produces, java.util.List<GoodsType> consumes,
                              int maxStock, int productionRate, int consumptionRate) {
        if (map.isFreeArea(x, y, w, h))
            map.placeFacility(x, y, w, h, name, produces, consumes, maxStock, productionRate, consumptionRate);
    }
}
