package hu.elte.cssr.model;

import java.io.Serializable;

public class CoachBus extends Vehicle implements java.io.Serializable {
    public CoachBus() {
        super(0.8f, 20, 30f, GoodsType.PASSENGERS);
    }
    @Override public String getTypeName() { return "Coach Bus"; }
}

