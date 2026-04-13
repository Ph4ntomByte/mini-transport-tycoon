package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EconomyTest {

    private Economy economy;

    @BeforeEach
    void setUp() {
        economy = new Economy(100_000);
    }

    @Test
    void initialCapitalIsCorrect() {
        assertEquals(100_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void deductCostReducesCapital() {
        economy.deductCost(30_000);
        assertEquals(70_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void addIncomeIncreasesCapital() {
        economy.addIncome(20_000);
        assertEquals(120_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void deductCostCanGoBelowZero() {
        economy.deductCost(200_000);
        assertTrue(economy.getCapital() < 0);
    }

    @Test
    void multipleTransactionsAreAccurate() {
        economy.deductCost(10_000);
        economy.addIncome(5_000);
        economy.deductCost(3_000);
        assertEquals(92_000f, economy.getCapital(), 0.01f);
    }
}
