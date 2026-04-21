package hu.elte.cssr.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EconomyTest {

    private Economy economy;

    @BeforeEach
    void setUp() { economy = new Economy(100_000f); }


    @Test
    void initialCapitalCorrect() {
        assertEquals(100_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void notBankruptInitially() {
        assertFalse(economy.isBankrupt());
    }


    @Test
    void addIncomeIncreasesCapital() {
        economy.addIncome(10_000f);
        assertEquals(110_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void addIncomeAccumulatesMultipleTimes() {
        economy.addIncome(5_000f);
        economy.addIncome(3_000f);
        assertEquals(108_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void addIncomeFromNegativeCapital() {
        economy.deductCost(150_000f);
        economy.addIncome(100_000f);
        assertEquals(50_000f, economy.getCapital(), 0.01f);
    }

    // ── deductCost ────────────────────────────────────────────────────────────

    @Test
    void deductCostReducesCapital() {
        economy.deductCost(30_000f);
        assertEquals(70_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void deductCostAccumulatesMultipleTimes() {
        economy.deductCost(10_000f);
        economy.deductCost(5_000f);
        assertEquals(85_000f, economy.getCapital(), 0.01f);
    }

    @Test
    void deductCostCanGoBelowZero() {
        economy.deductCost(200_000f);
        assertTrue(economy.getCapital() < 0);
    }

    @Test
    void deductCostFloatPrecision() {
        economy.deductCost(1_500.5f);
        assertEquals(98_499.5f, economy.getCapital(), 0.01f);
    }

    // ── isBankrupt ────────────────────────────────────────────────────────────

    @Test
    void isBankruptWhenNegative() {
        economy.deductCost(200_000f);
        assertTrue(economy.isBankrupt());
    }

    @Test
    void isBankruptAtExactlyZero() {
        economy.deductCost(100_000f);
        assertTrue(economy.isBankrupt()); // capital <= 0, so 0 is bankrupt
    }

    @Test
    void notBankruptWithPositiveCapital() {
        economy.deductCost(50_000f);
        assertFalse(economy.isBankrupt());
    }

    @Test
    void recoversFromBankruptcy() {
        economy.deductCost(200_000f);
        assertTrue(economy.isBankrupt());
        economy.addIncome(300_000f);
        assertFalse(economy.isBankrupt());
    }
}