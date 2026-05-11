package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manages forest tile growth and spreading. Trees grow every {@code GROWTH_INTERVAL} seconds
 * and spread to adjacent empty tiles every {@code SPREAD_INTERVAL} seconds.
 */
public class ForestManager implements java.io.Serializable {

    public static final int MAX_TREES = 4;
    public static final int ROAD_CLEAR_EXTRA_COST = 3_000;

    private static final float GROWTH_INTERVAL = 60f;
    private static final float SPREAD_INTERVAL = 60f;
    private static final float SPREAD_CHANCE = 0.25f;

    private final GameMap map;
    private final Random rng = new Random(42);

    private float growthTimer = 0f;
    private float spreadTimer = 0f;

    public ForestManager(GameMap map) {
        this.map = map;
        seedInitialForests();
    }

    private void seedInitialForests() {
        int w = map.getWidth();
        int h = map.getHeight();

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                Tile t = map.getTile(x, y);
                if (t.getType() == TileType.EMPTY && rng.nextFloat() < 0.08f) {
                    t.setType(TileType.FOREST);
                    t.setTreeCount(1 + rng.nextInt(MAX_TREES));
                }
            }
        }
    }

    public void update(float delta) {
        growthTimer += delta;
        spreadTimer += delta;

        // ✅ FIXED: no time loss (handles 2x, 4x, lag correctly)
        while (growthTimer >= GROWTH_INTERVAL) {
            growthTimer -= GROWTH_INTERVAL;
            growTrees();
        }

        while (spreadTimer >= SPREAD_INTERVAL) {
            spreadTimer -= SPREAD_INTERVAL;
            spreadForests();
        }
    }

    private void growTrees() {
        int w = map.getWidth();
        int h = map.getHeight();

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                Tile t = map.getTile(x, y);

                if (t.getType() == TileType.FOREST && t.getTreeCount() < MAX_TREES) {
                    if (rng.nextFloat() < 0.3f) {
                        t.setTreeCount(t.getTreeCount() + 1);
                    }
                }
            }
        }
    }

    private void spreadForests() {
        int w = map.getWidth();
        int h = map.getHeight();

        List<Tile> toSpread = new ArrayList<>();

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                Tile t = map.getTile(x, y);

                if (t.getType() == TileType.FOREST && t.getTreeCount() == MAX_TREES) {
                    toSpread.add(t);
                }
            }
        }

        for (Tile forest : toSpread) {
            if (rng.nextFloat() >= SPREAD_CHANCE) continue;

            int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};

            for (int[] d : dirs) {
                int nx = forest.getX() + d[0];
                int ny = forest.getY() + d[1];

                if (!map.inBounds(nx, ny)) continue;

                Tile neighbour = map.getTile(nx, ny);

                if (neighbour.getType() == TileType.EMPTY) {
                    neighbour.setType(TileType.FOREST);
                    neighbour.setTreeCount(1);
                    break;
                }
            }
        }
    }
}
