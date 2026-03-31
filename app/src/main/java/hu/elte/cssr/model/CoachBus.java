package hu.elte.cssr.model;

public class CoachBus extends Vehicle {
    public CoachBus() {
        super(0.8f, 20, 30f, GoodsType.PASSENGERS);
    }
    @Override public String getTypeName() { return "Coach Bus"; }
}
