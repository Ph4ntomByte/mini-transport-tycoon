package hu.elte.cssr.model;

import java.io.Serializable;

/** All transportable goods and passenger types. Each type carries a delivery {@code fee}. */
public enum GoodsType {
    IRON_ORE(100),
    WOOD(100),
    STEEL(100),
    PAPER(100),
    COAL(100),
    PASSENGERS(100);

    public final float fee;

    GoodsType(int fee) {
        this.fee = fee;
    }
}
