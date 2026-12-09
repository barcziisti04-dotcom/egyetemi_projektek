package com.team1.mini_transport_tycoon.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BudgetTest {

    @Test
    public void testPurchaseWithSufficientFunds() {
        Budget budget = new Budget(1000);

        boolean result = budget.purchase(400);

        assertTrue(result, "A vásárlásnak sikeresnek kell lennie, ha van elég pénz.");
        assertEquals(600, budget.getBalance(), "A 400 levonása után 600-nak kell maradnia.");
    }

    @Test
    public void testPurchaseWithInsufficientFunds() {
        Budget budget = new Budget(100);
        boolean result = budget.purchase(500);

        assertFalse(result, "A vásárlásnak el kell buknia, ha nincs elég pénz.");
        assertEquals(100, budget.getBalance(), "Sikertelen tranzakció esetén az egyenleg nem változhat.");
    }

    @Test
    public void testEarnIncreasesBalance() {
        Budget budget = new Budget(1000);
        budget.earn(250);
        assertEquals(1250, budget.getBalance());
    }

    @Test
    public void testChargeDecreasesBalance() {
        Budget budget = new Budget(1000);
        budget.charge(300);
        assertEquals(700, budget.getBalance());
    }

    @Test
    public void testStartingMoneyDefaultConstructor() {
        Budget budget = new Budget();
        assertEquals(Budget.STARTING_MONEY, budget.getBalance());
    }

    @Test
    public void testNegativeAmountThrowsException() {
        Budget budget = new Budget(1000);
        assertThrows(IllegalArgumentException.class, () -> budget.purchase(-50));
        assertThrows(IllegalArgumentException.class, () -> budget.earn(-50));
        assertThrows(IllegalArgumentException.class, () -> budget.charge(-50));
    }
}