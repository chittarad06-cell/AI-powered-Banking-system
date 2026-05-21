package com.novabank.model;

import java.math.BigDecimal;

public class Account {
    private final String id;
    private final String holderName;
    private final String type;
    private final String pin;
    private BigDecimal balance;
    private BigDecimal roundUpSavings;
    private BigDecimal emergencySavings;

    public Account(String id, String holderName, String type, String pin, BigDecimal balance, BigDecimal roundUpSavings,
                   BigDecimal emergencySavings) {
        this.id = id;
        this.holderName = holderName;
        this.type = type;
        this.pin = pin;
        this.balance = balance;
        this.roundUpSavings = roundUpSavings;
        this.emergencySavings = emergencySavings;
    }

    public String getId() {
        return id;
    }

    public String getHolderName() {
        return holderName;
    }

    public String getType() {
        return type;
    }

    public String getPin() {
        return pin;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public BigDecimal getRoundUpSavings() {
        return roundUpSavings;
    }

    public void setRoundUpSavings(BigDecimal roundUpSavings) {
        this.roundUpSavings = roundUpSavings;
    }

    public BigDecimal getEmergencySavings() {
        return emergencySavings;
    }

    public void setEmergencySavings(BigDecimal emergencySavings) {
        this.emergencySavings = emergencySavings;
    }
}
