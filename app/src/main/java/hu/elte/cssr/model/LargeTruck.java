package hu.elte.cssr.model;

/** Slow, high-capacity freight truck. Speed 0.7, cap 15. Carries any goods type. */
public class LargeTruck extends Vehicle {
    public LargeTruck() {
        this(GoodsType.IRON_ORE);
    }

    public LargeTruck(GoodsType goodsType) {
        super(0.7f, 15, 25f, goodsType);
    }
    @Override public String getTypeName() { return "Large Truck"; }
}
