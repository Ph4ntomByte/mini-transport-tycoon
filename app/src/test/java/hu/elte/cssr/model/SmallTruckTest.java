package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class SmallTruckTest {
    @Test void typeNameIsSmallTruck()    { assertEquals("Small Truck", new SmallTruck().getTypeName()); }
    @Test void defaultGoodsIsIronOre()  { assertEquals(GoodsType.IRON_ORE, new SmallTruck().getAcceptedGoods()); }
    @Test void customGoodsTypeIsSet()   { assertEquals(GoodsType.WOOD, new SmallTruck(GoodsType.WOOD).getAcceptedGoods()); }
    @Test void maintenanceCostPositive(){ assertTrue(new SmallTruck().getMaintenanceCost() > 0); }
}