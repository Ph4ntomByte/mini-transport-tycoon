package hu.elte.cssr.model;

import java.io.Serializable;

/**
 * A single cell in the game grid. Holds the tile type, optional stop/traffic-light flags,
 * tree count (for FOREST tiles), and bridge type (for BRIDGE tiles).
 */
public class Tile implements java.io.Serializable {
    private final int x;
    private final int y;
    private TileType type;
    private boolean hasStop;
    private int treeCount  = 0;
    private BridgeType bridgeType = null;
    private TrafficLight trafficLight = null;

    public Tile(int x, int y) {
        this.x = x;
        this.y = y;
        this.type = TileType.EMPTY;
        this.hasStop = false;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public TileType getType() { return type; }
    public void setType(TileType type) { this.type = type; }

    public boolean hasStop() { return hasStop; }
    public void setStop(boolean stop) { this.hasStop = stop; }

    public int getTreeCount() { return treeCount; }
    public void setTreeCount(int count) { this.treeCount = Math.max(0, Math.min(4, count)); }

    public BridgeType getBridgeType() { return bridgeType; }
    public void setBridgeType(BridgeType bt) { this.bridgeType = bt; }

    public boolean isPassable() { return type != TileType.WATER; }
    public boolean isRoad() { return type == TileType.ROAD; }

    public TrafficLight getTrafficLight() { return trafficLight; }
    public void setTrafficLight(TrafficLight tl) { this.trafficLight = tl; }
    public boolean hasTrafficLight() { return trafficLight != null; }
}
