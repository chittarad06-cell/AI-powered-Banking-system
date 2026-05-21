package com.novabank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {
    private final String id;
    private final String fromAccountId;
    private final String toAccountId;
    private final String type;
    private final BigDecimal amount;
    private final String note;
    private final String category;
    private final BigDecimal emergencySaved;
    private final int carbonScore;
    private final int ecoPoints;
    private final String sustainabilityBadge;
    private final LocalDateTime createdAt;
    private final boolean flagged;

    public Transaction(String id, String fromAccountId, String toAccountId, String type, BigDecimal amount, String note,
                       String category, BigDecimal emergencySaved, int carbonScore, int ecoPoints,
                       String sustainabilityBadge, LocalDateTime createdAt, boolean flagged) {
        this.id = id;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.type = type;
        this.amount = amount;
        this.note = note;
        this.category = category;
        this.emergencySaved = emergencySaved;
        this.carbonScore = carbonScore;
        this.ecoPoints = ecoPoints;
        this.sustainabilityBadge = sustainabilityBadge;
        this.createdAt = createdAt;
        this.flagged = flagged;
    }

    public String getId() {
        return id;
    }

    public String getFromAccountId() {
        return fromAccountId;
    }

    public String getToAccountId() {
        return toAccountId;
    }

    public String getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getNote() {
        return note;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getEmergencySaved() {
        return emergencySaved;
    }

    public int getCarbonScore() {
        return carbonScore;
    }

    public int getEcoPoints() {
        return ecoPoints;
    }

    public String getSustainabilityBadge() {
        return sustainabilityBadge;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isFlagged() {
        return flagged;
    }
}
