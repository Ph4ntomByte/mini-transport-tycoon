package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/**
 * Core map model. Owns the {@link Tile} grid and all entity registries (roads, stops,
 * routes, cities, facilities, garages, traffic lights). Provides BFS pathfinding,
 * placement/demolition logic, and bridge building.
 */
public class GameMap implements java.io.Serializable {
    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private final Map<Tile, Road> roads;
    private final List<Stop> stops;
    private final Map<Tile, Stop> stopMap;
    private final List<Route> routes;
    private final List<City> cities;
    private final List<IndustrialFacility> facilities;
    private final List<Garage> garages;
    private final Map<Tile, Garage> garageMap;
    private final List<TrafficLight> trafficLights;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[width][height];
        this.roads = new HashMap<>();
        this.stops = new ArrayList<>();
        this.stopMap = new HashMap<>();
        this.routes = new ArrayList<>();
        this.cities = new ArrayList<>();
        this.facilities = new ArrayList<>();
        this.garages = new ArrayList<>();
        this.garageMap = new HashMap<>();
        this.trafficLights = new ArrayList<>();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                tiles[x][y] = new Tile(x, y);
            }
        }
        placeCitiesAndFacilities();
    }

    private void placeCitiesAndFacilities() {
        int w = width, h = height;
        // 4 cities spread across map
        tryPlaceCity(2,     2,     3, 3, "Northville", 500);
        tryPlaceCity(w-6,   2,     3, 3, "Eastburg",   750);
        tryPlaceCity(2,     h-6,   3, 3, "Southton",   600);
        tryPlaceCity(w-6,   h-6,   3, 3, "Farfield",   550);

        // Simple 2-step chain:
        // Iron Mine produces Iron Ore
        // Steel Works consumes Iron Ore, produces Steel
        // Steel must be trucked to a city stop to earn income
        tryPlaceFacility(w/4,     h/2-1,  2, 2, "Iron Mine",   GoodsType.IRON_ORE,
                         new ArrayList<>(),
                         100, 5, 0);
        tryPlaceFacility(w*3/4-2, h/2-1,  2, 2, "Steel Works", GoodsType.STEEL,
                         Arrays.asList(GoodsType.IRON_ORE),
                         80,  3, 1);
    }


    public boolean isFreeArea(int startX, int startY, int w, int h) {
        for (int x = startX; x < startX + w; x++) {
            for (int y = startY; y < startY + h; y++) {
                if (!inBounds(x, y)) return false;
                TileType t = tiles[x][y].getType();
                if (t != TileType.EMPTY && t != TileType.FOREST) return false;
            }
        }
        return true;
    }

    private void tryPlaceCity(int startX, int startY, int w, int h, String name, int population) {
        if (isFreeArea(startX, startY, w, h)) placeCity(startX, startY, w, h, name, population);
    }

    private void tryPlaceFacility(int startX, int startY, int w, int h, String name,
                                   GoodsType produces, java.util.List<GoodsType> consumes,
                                   int maxStock, int productionRate, int consumptionRate) {
        if (isFreeArea(startX, startY, w, h))
            placeFacility(startX, startY, w, h, name, produces, consumes, maxStock, productionRate, consumptionRate);
    }

    public void placeCity(int startX, int startY, int w, int h, String name, int population) {
        City city = new City(name, population);
        for (int x = startX; x < startX + w && x < width; x++) {
            for (int y = startY; y < startY + h && y < height; y++) {
                tiles[x][y].setType(TileType.CITY);
                city.addOccupiedTile(tiles[x][y]);
            }
        }
        cities.add(city);
        // Build internal road network through the centre row and column of the city block
        // Vehicles can pathfind through the city using these roads
        int midY = startY + h / 2;
        int midX = startX + w / 2;
        for (int x = startX; x < startX + w && x < width; x++) {
            Tile t = tiles[x][midY];
            city.addInternalRoad(t);
            if (!roads.containsKey(t)) {
                Road road = new Road(t);
                roads.put(t, road);
            }
        }
        for (int y = startY; y < startY + h && y < height; y++) {
            Tile t = tiles[midX][y];
            city.addInternalRoad(t);
            if (!roads.containsKey(t)) {
                Road road = new Road(t);
                roads.put(t, road);
            }
        }
        // Connect internal roads to each other
        for (Tile t : city.getInternalRoads()) {
            Road road = roads.get(t);
            if (road == null) continue;
            for (Direction dir : Direction.values()) {
                int nx = t.getX() + dir.dx, ny = t.getY() + dir.dy;
                if (!inBounds(nx, ny)) continue;
                Road nb = roads.get(tiles[nx][ny]);
                if (nb != null) {
                    road.connect(dir, nb);
                    nb.connect(dir.opposite(), road);
                }
            }
        }
    }

    public void placeFacility(int startX, int startY, int w, int h, String name, GoodsType produces,
                               List<GoodsType> consumes, int maxStock, int productionRate, int consumptionRate) {
        IndustrialFacility facility = new IndustrialFacility(name, produces, consumes, maxStock, productionRate, consumptionRate);
        for (int x = startX; x < startX + w && x < width; x++) {
            for (int y = startY; y < startY + h && y < height; y++) {
                tiles[x][y].setType(TileType.FACILITY);
                facility.addOccupiedTile(tiles[x][y]);
            }
        }
        facilities.add(facility);
    }

    private boolean hasAdjacentRoad(int x, int y) {
        for (Direction dir : Direction.values()) {
            int nx = x + dir.dx;
            int ny = y + dir.dy;
            if (!inBounds(nx, ny)) continue;

            TileType neighborType = tiles[nx][ny].getType();
            if (neighborType == TileType.ROAD || neighborType == TileType.BRIDGE || neighborType == TileType.STOP) {
                return true;
            }
        }
        return false;
    }
    public boolean removeGarage(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        if (tile.getType() != TileType.GARAGE) return false;
        
        Garage garage = garageMap.remove(tile);
        if (garage != null) {
            garages.remove(garage);
        }
        tile.setType(TileType.EMPTY);
        return true;
    }
    public Tile getTile(int x, int y) {
        if (!inBounds(x, y)) return null;
        return tiles[x][y];
    }

    public boolean canPlaceGarage(int x, int y) {
        if (!inBounds(x, y)) return false;

        Tile tile = tiles[x][y];
        if (tile.getType() != TileType.EMPTY && tile.getType() != TileType.FOREST) {
            return false;
        }
        return hasAdjacentRoad(x, y);
    }

    public boolean placeGarage(int x, int y) {
        if (!canPlaceGarage(x, y)) return false;

        Tile tile = tiles[x][y];
        tile.setType(TileType.GARAGE);

        Garage garage = new Garage(tile);
        garages.add(garage);
        garageMap.put(tile, garage);

        return true;
    }

    public List<Garage> getGarages() {
        return garages;
    }

    public Garage getGarageAt(int x, int y) {
        if (!inBounds(x, y)) return null;
        return garageMap.get(tiles[x][y]);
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

    public boolean canDemolishRoad(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        return tile.getType() == TileType.ROAD && !tile.hasStop();
    }

    public boolean demolishRoad(int x, int y) {
        if (!canDemolishRoad(x, y)) return false;
        Tile tile = tiles[x][y];
        if (tile.hasTrafficLight()) {
            trafficLights.remove(tile.getTrafficLight());
            tile.setTrafficLight(null);
        }
        Road road = roads.remove(tile);
        if (road != null) {
            for (Direction d : Direction.values()) {
                Road neighbor = road.getConnection(d);
                if (neighbor != null) neighbor.getConnections().remove(d.opposite());
            }
        }
        tile.setType(TileType.EMPTY);
        return true;
    }

    public boolean canPlaceStop(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        if (tile.getType() != TileType.ROAD || tile.hasStop()) return false;
        // Stop must be adjacent to a city or facility tile
        for (Direction dir : Direction.values()) {
            int nx = x + dir.dx, ny = y + dir.dy;
            if (!inBounds(nx, ny)) continue;
            TileType t = tiles[nx][ny].getType();
            if (t == TileType.CITY || t == TileType.FACILITY) return true;
        }
        return false;
    }

    /** Returns a display name for the stop based on adjacent city/facility. */
    public String getStopName(int x, int y) {
        for (Direction dir : Direction.values()) {
            int nx = x + dir.dx, ny = y + dir.dy;
            if (!inBounds(nx, ny)) continue;
            TileType t = tiles[nx][ny].getType();
            if (t == TileType.FACILITY) {
                for (IndustrialFacility f : facilities)
                    if (f.getOccupiedTiles().contains(tiles[nx][ny])) return f.getName();
            }
            if (t == TileType.CITY) {
                for (City c : cities)
                    if (c.getOccupiedTiles().contains(tiles[nx][ny])) return c.getName();
            }
        }
        return "Stop (" + x + "," + y + ")";
    }

    public boolean placeStop(int x, int y) {
        if (!canPlaceStop(x, y)) return false;
        Tile tile = tiles[x][y];
        tile.setStop(true);
        Stop stop = new Stop(tile);
        // If adjacent to a consuming facility (e.g. Steel Works), this is a
        // delivery-only stop — vehicles drop off here but don't pick up
        for (Direction dir : Direction.values()) {
            int nx = x + dir.dx, ny = y + dir.dy;
            if (!inBounds(nx, ny)) continue;
            if (tiles[nx][ny].getType() == TileType.FACILITY) {
                for (IndustrialFacility f : facilities) {
                    if (f.getOccupiedTiles().contains(tiles[nx][ny]) && !f.getConsumes().isEmpty()) {
                        stop.setLoadingAllowed(false);
                    }
                }
            }
        }
        stops.add(stop);
        stopMap.put(tile, stop);
        return true;
    }

    public boolean removeStop(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        if (tile.getType() == TileType.ROAD && tile.hasStop()) {
            tile.setStop(false);
            Stop stop = stopMap.remove(tile);
            if (stop != null) {
                stops.remove(stop);
                for (Route r : routes) {
                    r.removeStop(stop);
                }
            }
            return true;
        }
        return false;
    }

    public Stop getStopAt(int x, int y) {
        if (!inBounds(x, y)) return null;
        return stopMap.get(tiles[x][y]);
    }

    public void removeRoute(Route route) {
        if (route.getAssignedVehicle() != null) {
            route.assignVehicle(null);
        }
        routes.remove(route);
    }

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

    /**
     * Creates a circular route from the given stops.
     * Validates that a road path exists between every consecutive stop pair
     * (including the wrap-around from last back to first).
     * Returns null if any segment is unreachable.
     */
    public Route createRoute(List<Stop> routeStops) {
        if (routeStops == null || routeStops.size() < 2) return null;

        // Validate every consecutive pair including wrap-around (circular route)
        for (int i = 0; i < routeStops.size(); i++) {
            Tile from = routeStops.get(i).getTile();
            Tile to   = routeStops.get((i + 1) % routeStops.size()).getTile();
            if (findPath(from, to) == null) return null;
        }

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
        if (from == to) return Collections.singletonList(from);

        Queue<Tile> queue = new LinkedList<>();
        Map<Tile, Tile> cameFrom = new HashMap<>();
        queue.add(from);
        cameFrom.put(from, null);

        while (!queue.isEmpty()) {
            Tile current = queue.poll();
            if (current == to) {
                return reconstructPath(cameFrom, to);
            }
            
            // 🔥 Allow starting from non-road tiles (garage, stops, etc)
            // but only explore through registered roads
            Road road = roads.get(current);
            if (road == null) {
                // If current is not a road, check adjacent tiles for roads
                for (Direction dir : Direction.values()) {
                    int nx = current.getX() + dir.dx;
                    int ny = current.getY() + dir.dy;
                    if (!inBounds(nx, ny)) continue;
                    
                    Tile neighbor = getTile(nx, ny);
                    if (neighbor == null) continue;
                    
                    Road neighborRoad = roads.get(neighbor);
                    if (neighborRoad != null && !cameFrom.containsKey(neighbor)) {
                        cameFrom.put(neighbor, current);
                        queue.add(neighbor);
                    }
                }
                continue;
            }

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

    public boolean canBuildBridge(int x, int y, BridgeType type) {
        if (!inBounds(x, y)) return false;
        if (tiles[x][y].getType() != TileType.WATER) return false;
        int spanH = 1, spanV = 1;
        for (int dx = 1; inBounds(x+dx, y) && tiles[x+dx][y].getType() == TileType.WATER; dx++) spanH++;
        for (int dx = 1; inBounds(x-dx, y) && tiles[x-dx][y].getType() == TileType.WATER; dx++) spanH++;
        for (int dy = 1; inBounds(x, y+dy) && tiles[x][y+dy].getType() == TileType.WATER; dy++) spanV++;
        for (int dy = 1; inBounds(x, y-dy) && tiles[x][y-dy].getType() == TileType.WATER; dy++) spanV++;
        return Math.max(spanH, spanV) <= type.maxSpan;
    }

    public boolean buildBridge(int x, int y, BridgeType type) {
        if (!canBuildBridge(x, y, type)) return false;
        Tile tile = tiles[x][y];
        tile.setType(TileType.BRIDGE);
        tile.setBridgeType(type);

        Road road = new Road(tile);
        road.setSpeedLimit((int) (type.speedLimit * 10));
        roads.put(tile, road);

        for (Direction d : Direction.values()) {
            int nx = x + d.dx;
            int ny = y + d.dy;
            if (!inBounds(nx, ny)) continue;

            Road neighbor = roads.get(tiles[nx][ny]);
            if (neighbor != null) {
                road.connect(d, neighbor);
                neighbor.connect(d.opposite(), road);
            }
        }
        return true;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isIntersection(int x, int y) {
        if (!inBounds(x, y)) return false;
        Road road = roads.get(tiles[x][y]);
        return road != null && road.isIntersection();
    }

    public boolean canPlaceTrafficLight(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        if (tile.hasTrafficLight()) return false;
        if (tile.hasStop()) return false;
        Road road = roads.get(tile);
        return road != null && road.isIntersection();
    }

    public boolean placeTrafficLight(int x, int y) {
        if (!canPlaceTrafficLight(x, y)) return false;
        Tile tile = tiles[x][y];
        Road road = roads.get(tile);
        List<Direction> dirs = new ArrayList<>();
        for (Direction d : Direction.values()) {
            if (road.getConnection(d) != null) dirs.add(d);
        }
        List<Direction> phases = new ArrayList<>();
        for (Direction d : dirs) {
            Direction opp = d.opposite();
            boolean oppAlready = phases.contains(opp);
            if (!oppAlready) phases.add(d);
        }
        TrafficLight tl = new TrafficLight(tile, phases);
        tile.setTrafficLight(tl);
        trafficLights.add(tl);
        return true;
    }

    public boolean removeTrafficLight(int x, int y) {
        if (!inBounds(x, y)) return false;
        Tile tile = tiles[x][y];
        TrafficLight tl = tile.getTrafficLight();
        if (tl == null) return false;
        tile.setTrafficLight(null);
        trafficLights.remove(tl);
        return true;
    }

    public void updateTrafficLights(float delta) {
        for (TrafficLight tl : trafficLights) {
            tl.update(delta);
        }
    }

    public List<TrafficLight> getTrafficLights() { return trafficLights; }

    public List<City> getCities() {
        return cities;
    }

    public List<IndustrialFacility> getFacilities() {
        return facilities;
    }
}
