package hu.elte.cssr.model;

import java.io.Serializable;

/** Preset map dimensions for new game creation. */
public enum MapSize {
    SMALL(35, 25),
    MEDIUM(70, 45),
    LARGE(110, 70);

    public final int width;
    public final int height;

    MapSize(int width, int height) {
        this.width = width;
        this.height = height;
    }
}
