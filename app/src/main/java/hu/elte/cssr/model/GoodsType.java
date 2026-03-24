package hu.elte.cssr.model;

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
