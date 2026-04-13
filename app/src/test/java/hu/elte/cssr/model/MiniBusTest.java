package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class MiniBusTest {
    @Test void typeNameIsMiniBus()  { assertEquals("Mini Bus",  new MiniBus().getTypeName()); }
    @Test void acceptsPassengers()  { assertEquals(GoodsType.PASSENGERS, new MiniBus().getAcceptedGoods()); }
    @Test void speedIsPositive()    { assertTrue(new MiniBus().getSpeed() > 0); }
    @Test void capacityIsPositive() { assertTrue(new MiniBus().getCapacity() > 0); }
}