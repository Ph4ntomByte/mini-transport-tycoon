package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.Random;

/**
 * Procedural terrain generator for water features. Generates lakes (circular wobbled blobs)
 * and rivers (random-drift horizontal or vertical paths) using a seeded RNG.
 */
public class WaterGenerator implements java.io.Serializable {

    private final GameMap map;
    private final Random  rng;

    public WaterGenerator(GameMap map, long seed) {
        this.map = map;
        this.rng = new Random(seed);
    }

    public void generate() {
        int w = map.getWidth();
        int h = map.getHeight();

        int numLakes   = 1 + w / 25;
        int numRivers  = 1 + w / 30;

        for (int i = 0; i < numLakes; i++) generateLake(w, h);
        for (int i = 0; i < numRivers; i++) generateRiver(w, h);
    }

    private void generateLake(int w, int h) {
        int cx = 6 + rng.nextInt(w - 12);
        int cy = 6 + rng.nextInt(h - 12);
        int radius = 2 + rng.nextInt(3);

        for (int x = cx - radius - 1; x <= cx + radius + 1; x++) {
            for (int y = cy - radius - 1; y <= cy + radius + 1; y++) {
                if (!map.inBounds(x, y)) continue;
                double dist = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy));
                double wobble = 0.6 + 0.4 * rng.nextDouble();
                if (dist <= radius * wobble) {
                    setWater(x, y);
                }
            }
        }
    }

    private void generateRiver(int w, int h) {
        boolean horizontal = rng.nextBoolean();
        int x, y;

        if (horizontal) {
            x = 0;
            y = 5 + rng.nextInt(h - 10);
        } else {
            x = 5 + rng.nextInt(w - 10);
            y = 0;
        }

        int steps = horizontal ? w : h;
        int drift = 0;

        for (int i = 0; i < steps; i++) {
            if (!map.inBounds(x, y)) break;

            setWater(x, y);
            if (rng.nextFloat() < 0.3f) setWater(x + (horizontal ? 0 : 1), y + (horizontal ? 1 : 0));

            if (horizontal) {
                x++;
                drift += rng.nextInt(3) - 1;
                drift = Math.max(-2, Math.min(2, drift));
                y = Math.max(2, Math.min(h - 3, y + (drift > 0 ? 1 : drift < 0 ? -1 : 0)));
            } else {
                y++;
                drift += rng.nextInt(3) - 1;
                drift = Math.max(-2, Math.min(2, drift));
                x = Math.max(2, Math.min(w - 3, x + (drift > 0 ? 1 : drift < 0 ? -1 : 0)));
            }
        }
    }

    private void setWater(int x, int y) {
        if (!map.inBounds(x, y)) return;
        Tile t = map.getTile(x, y);
        if (t.getType() == TileType.CITY || t.getType() == TileType.FACILITY) return;
        t.setType(TileType.WATER);
    }
}
