package hu.elte.cssr.model;

public enum MapSize {
    SMALL(16, 16),
    MEDIUM(32, 32),
    LARGE(64, 64);

    public final int width;
    public final int height;

    MapSize(int width, int height) {
        this.width = width;
        this.height = height;
    }
}