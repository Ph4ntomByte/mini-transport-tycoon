package hu.elte.cssr.model;

public class Tile {
    private final int x;
    private final int y;
    private TileType type;

    public Tile(int x, int y) {
        this.x = x;
        this.y = y;
        this.type = TileType.EMPTY;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public TileType getType() { return type; }
    public void setType(TileType type) { this.type = type; }
    public boolean isPassable() { return type != TileType.WATER; }
}