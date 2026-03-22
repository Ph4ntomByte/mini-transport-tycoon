package hu.elte.cssr.model;

public class GameMap {
    private final int width;
    private final int height;
    private final Tile[][] tiles;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                tiles[x][y] = new Tile(x, y);
            }
        }

        placeCitiesAndFacilities();
    }

    private void placeCitiesAndFacilities() {
        placeEntity(2, 2, 3, 3, TileType.CITY);
        placeEntity(10, 2, 3, 3, TileType.CITY);
        placeEntity(2, 10, 3, 3, TileType.CITY);

        placeEntity(6, 6, 2, 2, TileType.FACILITY);
        placeEntity(12, 8, 2, 2, TileType.FACILITY);
        placeEntity(4, 14, 2, 2, TileType.FACILITY);
    }

    private void placeEntity(int startX, int startY, int w, int h, TileType type) {
        for (int x = startX; x < startX + w && x < width; x++) {
            for (int y = startY; y < startY + h && y < height; y++) {
                tiles[x][y].setType(type);
            }
        }
    }

    public Tile getTile(int x, int y) {
        if (!inBounds(x, y)) return null;
        return tiles[x][y];
    }

    public boolean canBuildRoad(int x, int y) {
        if (!inBounds(x, y)) return false;
        TileType type = tiles[x][y].getType();
        return type == TileType.EMPTY || type == TileType.FOREST;
    }

    public boolean buildRoad(int x, int y) {
        if (!canBuildRoad(x, y)) return false;
        tiles[x][y].setType(TileType.ROAD);
        return true;
    }

    public boolean canPlaceStop(int x, int y) {
        if (!inBounds(x, y)) return false;
        return tiles[x][y].getType() == TileType.ROAD;
    }

    public boolean placeStop(int x, int y) {
        if (!canPlaceStop(x, y)) return false;
        tiles[x][y].setType(TileType.STOP);
        return true;
    }

    public boolean canDemolish(int x, int y) {
        if (!inBounds(x, y)) return false;
        TileType type = tiles[x][y].getType();
        return type == TileType.ROAD || type == TileType.STOP || type == TileType.GARAGE;
    }

    public boolean demolish(int x, int y) {
        if (!canDemolish(x, y)) return false;
        tiles[x][y].setType(TileType.EMPTY);
        return true;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}