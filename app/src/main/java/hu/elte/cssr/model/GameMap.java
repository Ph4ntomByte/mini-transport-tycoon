package hu.elte.cssr.model;

public class GameMap {
    private final int width;
    private final int height;
    private final Tile[][] tiles;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[width][height];
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++)
                tiles[x][y] = new Tile(x, y);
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
        for (int x = startX; x < startX + w && x < width; x++)
            for (int y = startY; y < startY + h && y < height; y++)
                tiles[x][y].setType(type);
    }

    public Tile getTile(int x, int y) {
        if (!inBounds(x, y)) return null;
        return tiles[x][y];
    }

    public boolean canBuildRoad(int x, int y) {
        if (!inBounds(x, y)) return false;
        TileType t = tiles[x][y].getType();
        return t == TileType.EMPTY || t == TileType.FOREST;
    }

    public boolean buildRoad(int x, int y) {
        if (!canBuildRoad(x, y)) return false;
        tiles[x][y].setType(TileType.ROAD);
        return true;
    }

    // Road demolition
    public boolean canDemolishRoad(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        // Can only demolish roads that don't have stops on them
        return tile.getType() == TileType.ROAD && !tile.hasStop();
    }

    public boolean demolishRoad(int x, int y) {
        if (!canDemolishRoad(x, y)) return false;
        tiles[x][y].setType(TileType.EMPTY);
        return true;
    }

    // Stop placement and removal
    public boolean canPlaceStop(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        
        // Must be a road tile without a stop
        if (tile.getType() != TileType.ROAD || tile.hasStop()) {
            return false;
        }
        
        // Must be adjacent to a city or facility
        return isAdjacentToCityOrFacility(x, y);
    }

    public boolean placeStop(int x, int y) {
        if (!canPlaceStop(x, y)) return false;
        tiles[x][y].setStop(true);
        return true;
    }

    public boolean removeStop(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        if (tile.getType() == TileType.ROAD && tile.hasStop()) {
            tile.setStop(false);
            return true;
        }
        return false;
    }

    // Helper method to check if a tile is adjacent to a city or facility
    private boolean isAdjacentToCityOrFacility(int x, int y) {
        int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int[] dir : directions) {
            int nx = x + dir[0];
            int ny = y + dir[1];
            if (inBounds(nx, ny)) {
                TileType type = tiles[nx][ny].getType();
                if (type == TileType.CITY || type == TileType.FACILITY) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
}