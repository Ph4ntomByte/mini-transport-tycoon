package hu.elte.cssr.model;

import java.io.Serializable;

/**
 * Available bridge types with varying cost, maximum water span, and speed limits.
 * Span is measured in tiles; the bridge cannot be built if the water body is wider.
 */
public enum BridgeType {
    WOODEN("Wooden Bridge", 2_000, 3, 0.6f),
    STONE ("Stone Bridge",  6_000, 6, 1.0f),
    STEEL ("Steel Bridge",  15_000, 12, 1.4f);

    public final String displayName;
    public final int    cost;
    public final int    maxSpan;
    public final float  speedLimit;

    BridgeType(String displayName, int cost, int maxSpan, float speedLimit) {
        this.displayName = displayName;
        this.cost        = cost;
        this.maxSpan     = maxSpan;
        this.speedLimit  = speedLimit;
    }
}
