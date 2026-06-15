package com.example.coordinator.dto;

import java.math.BigDecimal;

public class TransferEvent {
    private String transactionId;
    private Long senderId;
    private Long receiverId;
    private BigDecimal amount;
    private String eventType;
    private boolean simulateFailure;

    public TransferEvent() {
    }

    public TransferEvent(String transactionId, Long senderId, Long receiverId, BigDecimal amount, String eventType, boolean simulateFailure) {
        this.transactionId = transactionId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.amount = amount;
        this.eventType = eventType;
        this.simulateFailure = simulateFailure;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public boolean isSimulateFailure() {
        return simulateFailure;
    }

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }
}
