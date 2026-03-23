package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public class GameMap {
    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private final Map<Tile, Road> roads;
    private final List<Stop> stops;
    private final List<Route> routes;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[width][height];
        this.roads = new HashMap<>();
        this.stops = new ArrayList<>();
        this.routes = new ArrayList<>();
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
        Tile tile = tiles[x][y];
        tile.setType(TileType.ROAD);

        Road road = new Road(tile);
        roads.put(tile, road);
        for (Direction dir : Direction.values()) {
            int nx = x + dir.dx;
            int ny = y + dir.dy;
            if (inBounds(nx, ny)) {
                Road neighborRoad = roads.get(tiles[nx][ny]);
                if (neighborRoad != null) {
                    road.connect(dir, neighborRoad);
                    neighborRoad.connect(dir.opposite(), road);
                }
            }
        }
        return true;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public boolean canBuildStop(int x, int y) {
        if (!inBounds(x, y)) return false;
        return tiles[x][y].getType() == TileType.ROAD;
    }

    public Stop buildStop(int x, int y) {
        if (!canBuildStop(x, y)) return null;
        Tile tile = tiles[x][y];
        tile.setType(TileType.STOP);
        Stop stop = new Stop(tile);
        stops.add(stop);
        if (!roads.containsKey(tile)) {
            Road road = new Road(tile);
            roads.put(tile, road);
            for (Direction dir : Direction.values()) {
                int nx = x + dir.dx;
                int ny = y + dir.dy;
                if (inBounds(nx, ny)) {
                    Road neighborRoad = roads.get(tiles[nx][ny]);
                    if (neighborRoad != null) {
                        road.connect(dir, neighborRoad);
                        neighborRoad.connect(dir.opposite(), road);
                    }
                }
            }
        }
        return stop;
    }

    public Route createRoute(List<Stop> routeStops) {
        if (routeStops == null || routeStops.size() < 2) return null;
        Route route = new Route();
        for (Stop stop : routeStops) {
            route.addStop(stop);
        }
        routes.add(route);
        return route;
    }

    public Road getRoad(Tile tile) {
        return roads.get(tile);
    }

    public List<Stop> getStops() {
        return stops;
    }

    public List<Route> getRoutes() {
        return routes;
    }

    public List<Tile> findPath(Tile from, Tile to) {
        if (from == null || to == null) return null;
        if (from == to) return List.of(from);
        Queue<Tile> queue = new LinkedList<>();
        Map<Tile, Tile> cameFrom = new HashMap<>();
        queue.add(from);
        cameFrom.put(from, null);
        while (!queue.isEmpty()) {
            Tile current = queue.poll();
            if (current == to) {
                return reconstructPath(cameFrom, to);
            }
            Road road = roads.get(current);
            if (road == null) continue;
            for (Direction dir : Direction.values()) {
                Road neighbor = road.getConnection(dir);
                if (neighbor != null && !cameFrom.containsKey(neighbor.getTile())) {
                    cameFrom.put(neighbor.getTile(), current);
                    queue.add(neighbor.getTile());
                }
            }
        }
        return null;
    }

    private List<Tile> reconstructPath(Map<Tile, Tile> cameFrom, Tile to) {
        List<Tile> path = new ArrayList<>();
        Tile current = to;
        while (current != null) {
            path.add(current);
            current = cameFrom.get(current);
        }
        Collections.reverse(path);
        return path;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
}