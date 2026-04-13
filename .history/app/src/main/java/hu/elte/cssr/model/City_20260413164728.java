package hu.elte.cssr.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class City {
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
            if (type == GoodsType.IRON_ORE || type == GoodsType.WOOD || type == GoodsType.COAL) {
                continue; // Cities only demand finished products and passengers
            }
            demand.put(type, 10 + random.nextInt(20));
        }
    }

    public void update(float deltaTime) {
        demandTimer += deltaTime;
        if (demandTimer >= DEMAND_UPDATE_INTERVAL) {
            updateDemand();
            demandTimer = 0;
        }
    }

    public void updateDemand() {
        for (GoodsType type : GoodsType.values()) {
            if (type == GoodsType.IRON_ORE || type == GoodsType.WOOD || type == GoodsType.COAL) {
                continue;
            }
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
    }

    public void grow() {
        size++;
        population += 100;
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
