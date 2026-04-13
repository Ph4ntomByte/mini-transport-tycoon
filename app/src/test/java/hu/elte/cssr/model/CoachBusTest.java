package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


class CoachBusTest {
    @Test void typeNameIsCoachBus()         { assertEquals("Coach Bus", new CoachBus().getTypeName()); }
    @Test void hasGreaterCapacityThanMini() { assertTrue(new CoachBus().getCapacity() > new MiniBus().getCapacity()); }
    @Test void slowertThanMiniBus()         { assertTrue(new CoachBus().getSpeed() < new MiniBus().getSpeed()); }
}