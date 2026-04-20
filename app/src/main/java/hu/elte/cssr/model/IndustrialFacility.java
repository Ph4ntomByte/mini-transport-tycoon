package hu.elte.cssr.model;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * An industrial facility that produces goods and optionally consumes input goods.
 * Raw producers (e.g. Iron Mine) accumulate stock automatically; processors
 * (e.g. Steel Works) consume input stock before producing output.
 */
public class IndustrialFacility implements java.io.Serializable {
    private static int nextId = 1;

    private final int id;
    private final String name;
    private final List<Tile> occupiedTiles;
    private final GoodsType produces;
    private final List<GoodsType> consumes;
    private int stock;
    private final int maxStock;
    private final int productionRate;
    private final int consumptionRate;
    private float productionTimer;
    private float consumptionTimer;
    private final Map<GoodsType, Integer> inputStock;

    public IndustrialFacility(String name, GoodsType produces, List<GoodsType> consumes,
                              int maxStock, int productionRate, int consumptionRate) {
        this.id = nextId++;
        this.name = name;
        this.occupiedTiles = new ArrayList<>();
        this.produces = produces;
        this.consumes = consumes != null ? new ArrayList<>(consumes) : new ArrayList<>();
        this.stock = 0;
        this.maxStock = maxStock;
        this.productionRate = productionRate;
        this.consumptionRate = consumptionRate;
        this.productionTimer = 0;
        this.consumptionTimer = 0;
        this.inputStock = new EnumMap<>(GoodsType.class);
        for (GoodsType g : this.consumes) inputStock.put(g, 0);
    }

    public void update(float deltaTime) {
        productionTimer += deltaTime;
        consumptionTimer += deltaTime;

        // ✅ FIXED: no time loss, works with 2x / 4x / lag
        while (productionTimer >= 1.0f) {
            productionTimer -= 1.0f;
            produce();
        }

        while (consumptionTimer >= 1.0f) {
            consumptionTimer -= 1.0f;

            for (GoodsType type : consumes) {
                consume(type, consumptionRate);
            }
        }
    }

    public void produce() {
        if (stock >= maxStock) return;
        if (!consumes.isEmpty()) {
            // Check all inputs are available
            for (GoodsType g : consumes) {
                if (inputStock.getOrDefault(g, 0) < consumptionRate) return;
            }
            // Consume inputs
            for (GoodsType g : consumes) {
                inputStock.put(g, inputStock.get(g) - consumptionRate);
            }
        }
        stock = Math.min(stock + productionRate, maxStock);
    }

    /** Deliver raw goods to this facility's input buffer. Returns amount accepted. */
    public int deliverInput(GoodsType type, int amount) {
        if (!consumes.contains(type)) return 0;
        int current = inputStock.getOrDefault(type, 0);
        int accepted = Math.min(amount, maxStock - current);
        inputStock.put(type, current + accepted);
        return accepted;
    }

    public int getInputStock(GoodsType type) {
        return inputStock.getOrDefault(type, 0);
    }

    public boolean consume(GoodsType type, int amount) {
        // You currently only check if it consumes this type
        // (No stock tracking implemented yet)
        return consumes.contains(type);
    }

    public int getStock() {
        return stock;
    }

    public GoodsType getProduces() {
        return produces;
    }

    public List<GoodsType> getConsumes() {
        return consumes;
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

    public int getMaxStock() {
        return maxStock;
    }

    public void addOccupiedTile(Tile tile) {
        if (!occupiedTiles.contains(tile)) {
            occupiedTiles.add(tile);
        }
    }

    public int takeStock(int amount) {
        int taken = Math.min(amount, stock);
        stock -= taken;
        return taken;
    }

    public void addStock(int amount) {
        stock = Math.min(stock + amount, maxStock);
    }
}