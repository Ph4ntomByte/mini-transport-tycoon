package hu.elte.cssr.model;

import java.io.Serializable;

/** Fast, low-capacity freight truck. Speed 1.0, cap 5. Carries any goods type. */
public class SmallTruck extends Vehicle implements java.io.Serializable {
    public SmallTruck() {
        this(GoodsType.IRON_ORE);
    }

    public SmallTruck(GoodsType goodsType) {
        super(1.0f, 5, 10f, goodsType);
    }
    @Override public String getTypeName() { return "Small Truck"; }
}

