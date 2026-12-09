package com.team1.mini_transport_tycoon.model;

public class Budget {
    public static final int STARTING_MONEY = 100000;
    private int balance;

    public Budget() {
        this.balance = STARTING_MONEY;
    }
    public Budget(int initialBalance) {
        this.balance = initialBalance;
    }
    public int getBalance() {
        return balance;
    }
    public boolean purchase(int amount) {
        validTransaction(amount);
        if (amount <= balance) {
            balance -= amount;
            return true;
        }
        return false;
    }
    public void charge(int amount) {
        validTransaction(amount);
        balance -= amount;
    }
    public void earn(int amount) {
        validTransaction(amount);
        balance += amount;
    }
    private void validTransaction(int amount) throws IllegalArgumentException {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
    }
}
