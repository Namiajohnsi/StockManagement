package com.stock.model;

import java.sql.Timestamp;

public class StockLog {
    private int id;
    private int productId;
    private String productName;
    private String changeType; // IN or OUT
    private int quantity;
    private String referenceId;
    private Timestamp logDate;
    private int loggedBy;
    private String loggedByUsername;

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public Timestamp getLogDate() {
        return logDate;
    }

    public void setLogDate(Timestamp logDate) {
        this.logDate = logDate;
    }

    public int getLoggedBy() {
        return loggedBy;
    }

    public void setLoggedBy(int loggedBy) {
        this.loggedBy = loggedBy;
    }

    public String getLoggedByUsername() {
        return loggedByUsername;
    }

    public void setLoggedByUsername(String loggedByUsername) {
        this.loggedByUsername = loggedByUsername;
    }
}
