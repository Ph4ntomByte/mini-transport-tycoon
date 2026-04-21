package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A player-visible city that generates passenger demand and consumes delivered goods.
 * Grows over time by expanding into adjacent tiles, with growth accelerated by deliveries.
 * Demand per goods type fluctuates randomly every {@code DEMAND_UPDATE_INTERVAL} seconds.
 */
public class City implements java.io.Serializable {
    private static int nextId = 1;
    private static final float DEMAND_UPDATE_INTERVAL = 10.0f;
    private static final int DEMAND_CHANGE_AMOUNT = 5;
    private static final int MIN_DEMAND = 0;
    private static final int MAX_DEMAND = 100;

    private final int id;
    private final String name;
    private final List<Tile> occupiedTiles;
    private final List<Tile> internalRoads;
    private final Map<GoodsType, Integer> demand;
    private int population;
    private int size;
    private int deliveryCount;
    private float demandTimer;
    private float growthProgress = 0f;
    private float growthRate = 0.01f;
    private int maxSize = 50;
    private final Random random;

    public City(String name, int initialPopulation) {
        this.id = nextId++;
        this.name = name;
        this.occupiedTiles = new ArrayList<>();
        this.internalRoads = new ArrayList<>();
        this.demand = new EnumMap<>(GoodsType.class);
        this.population = initialPopulation;
        this.size = 1;
        this.deliveryCount = 0;
        this.demandTimer = 0;
        this.random = new Random();
        initializeDemand();
    }

    private void initializeDemand() {
        for (GoodsType type : GoodsType.values()) {
            demand.put(type, 10 + random.nextInt(20));
        }
    }

    public void update(float deltaTime, GameMap gameMap) {
        demandTimer += deltaTime;

        // ✅ FIXED: no time loss, works correctly at 2x / 4x / lag
        while (demandTimer >= DEMAND_UPDATE_INTERVAL) {
            demandTimer -= DEMAND_UPDATE_INTERVAL;
            updateDemand();
        }

        // Growth progression
        growthProgress += growthRate * deltaTime;
        if (growthProgress >= 1.0f) {
            grow(gameMap);
            growthProgress = 0f;
        }
    }

    public void updateDemand() {
        for (GoodsType type : GoodsType.values()) {
            int current = demand.getOrDefault(type, 0);
            int change = random.nextInt(DEMAND_CHANGE_AMOUNT * 2 + 1) - DEMAND_CHANGE_AMOUNT;
            int newDemand = Math.max(MIN_DEMAND, Math.min(MAX_DEMAND, current + change));
            demand.put(type, newDemand);
        }
    }

    public int getDemand(GoodsType type) {
        return demand.getOrDefault(type, 0);
    }

    public void receiveDelivery(GoodsType type, int amount) {
        deliveryCount++;
        int current = demand.getOrDefault(type, 0);
        demand.put(type, Math.max(0, current - amount));
        
        // Growth boost from deliveries
        growthRate += amount * 0.0005f;
        if (type == GoodsType.PASSENGERS) {
            growthRate += amount * 0.001f;
        }
        growthRate = Math.min(growthRate, 0.05f);
    }

    public void grow() {
        size++;
        population += 100;
    }

    private void grow(GameMap gameMap) {
        // Stop if city is at max size
        if (size >= maxSize) {
            return;
        }

        // Find adjacent tiles
        List<Tile> adjacentTiles = new ArrayList<>();
        for (Tile cityTile : occupiedTiles) {
            int x = cityTile.getX();
            int y = cityTile.getY();
            
            // Check 4-directional neighbors
            int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
            for (int[] dir : directions) {
                int nx = x + dir[0];
                int ny = y + dir[1];
                
                if (!gameMap.inBounds(nx, ny)) continue;
                
                Tile neighbor = gameMap.getTile(nx, ny);
                if (neighbor == null) continue;
                
                // Check if tile is valid for expansion
                TileType tileType = neighbor.getType();
                if (tileType == TileType.WATER || tileType == TileType.CITY || 
                    tileType == TileType.FACILITY || tileType == TileType.GARAGE) {
                    continue;
                }
                
                // Skip if it has a stop
                if (neighbor.hasStop()) {
                    continue;
                }
                
                // Skip if it's a player-built road
                if (tileType == TileType.ROAD) {
                    continue;
                }
                
                if (!adjacentTiles.contains(neighbor)) {
                    adjacentTiles.add(neighbor);
                }
            }
        }
        
        // No valid tiles to expand to
        if (adjacentTiles.isEmpty()) {
            return;
        }
        
        // Pick one random tile
        Tile expandTile = adjacentTiles.get(random.nextInt(adjacentTiles.size()));
        
        // Convert to city
        expandTile.setType(TileType.CITY);
        occupiedTiles.add(expandTile);
        grow();
        
        // Simple road continuity: add internal road between cities if possible
        int expandX = expandTile.getX();
        int expandY = expandTile.getY();
        
        for (Tile cityTile : occupiedTiles) {
            if (cityTile == expandTile) continue;
            
            int cityX = cityTile.getX();
            int cityY = cityTile.getY();
            
            // Check if adjacent (Manhattan distance = 1)
            if ((Math.abs(cityX - expandX) == 1 && cityY == expandY) ||
                (Math.abs(cityY - expandY) == 1 && cityX == expandX)) {
                
                // Find the tile between them
                int midX = (cityX + expandX) / 2;
                int midY = (cityY + expandY) / 2;
                
                if (gameMap.inBounds(midX, midY)) {
                    Tile midTile = gameMap.getTile(midX, midY);
                    if (midTile != null && midTile.getType() != TileType.ROAD && 
                        !occupiedTiles.contains(midTile) && !midTile.hasStop()) {
                        midTile.setType(TileType.ROAD);
                        internalRoads.add(midTile);
                        break;
                    }
                }
            }
        }
    }

    public boolean canExpandTo(Tile tile) {
        if (tile == null) return false;
        TileType type = tile.getType();
        return type == TileType.EMPTY || type == TileType.FOREST;
    }

    public void expandInto(Tile tile) {
        if (canExpandTo(tile)) {
            tile.setType(TileType.CITY);
            occupiedTiles.add(tile);
            grow();
        }
    }

    public float getGrowthProgress() {
        return growthProgress;
    }

    public float getCurrentGrowthRate() {
        return growthRate;
    }

    public float getGrowthRate() {
        return deliveryCount > 0 ? 1.0f + (deliveryCount * 0.1f) : 1.0f;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Tile> getOccupiedTiles() {
        return occupiedTiles;
    }

    public List<Tile> getInternalRoads() {
        return internalRoads;
    }

    public int getPopulation() {
        return population;
    }

    public int getSize() {
        return size;
    }

    public int getDeliveryCount() {
        return deliveryCount;
    }

    public void addOccupiedTile(Tile tile) {
        if (!occupiedTiles.contains(tile)) {
            occupiedTiles.add(tile);
        }
    }

    public void addInternalRoad(Tile tile) {
        if (!internalRoads.contains(tile)) {
            internalRoads.add(tile);
        }
    }
}