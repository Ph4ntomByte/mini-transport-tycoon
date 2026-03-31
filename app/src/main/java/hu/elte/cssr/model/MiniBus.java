package hu.elte.cssr.model;

/** Fast, small-capacity passenger bus. Speed 1.2, cap 8. */
public class MiniBus extends Vehicle {
    public MiniBus() {
        super(1.2f, 8, 15f, GoodsType.PASSENGERS);
    }
    @Override public String getTypeName() { return "Mini Bus"; }
}
