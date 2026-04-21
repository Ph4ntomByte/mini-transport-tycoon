package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LargeTruckTest {
    @Test void typeNameIsLargeTruck()            { assertEquals("Large Truck", new LargeTruck().getTypeName()); }
    @Test void hasGreaterCapacityThanSmall()     { assertTrue(new LargeTruck().getCapacity() > new SmallTruck().getCapacity()); }
    @Test void slowerThanSmallTruck()            { assertTrue(new LargeTruck().getSpeed() < new SmallTruck().getSpeed()); }
    @Test void customGoodsTypeIsSet()            { assertEquals(GoodsType.COAL, new LargeTruck(GoodsType.COAL).getAcceptedGoods()); }
}
