package hu.elte.cssr.model;

import java.io.Serializable;

public class Economy implements java.io.Serializable {
    private float capital;
    private float totalIncome;
    private float totalExpenses;

    public Economy(float startingCapital){
        this.capital = startingCapital;
        this.totalIncome = 0;
        this.totalExpenses = 0;
    }

    public float getCapital() {
        return this.capital;
    }

    public void addIncome(float amount){
        this.totalIncome += amount;
        this.capital += amount;
    }

    public void deductCost(float amount){
        this.totalExpenses += amount;
        this.capital -= amount;
    }

    public boolean isBankrupt(){
        return this.capital <=0;
    }

    public float calculateDeliveryIncome(GoodsType type, int amount, int demand){
        float deliveryIncome = (float) ((amount * type.fee) * (demand * 0.10));
        addIncome(deliveryIncome);
        return deliveryIncome;
    }
}
