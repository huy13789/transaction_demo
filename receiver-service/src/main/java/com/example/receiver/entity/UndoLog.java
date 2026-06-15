package com.example.receiver.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "undo_logs")
public class UndoLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String transactionId;
    private Long senderId;
    private BigDecimal senderBeforeBalance;
    private Long receiverId;
    private BigDecimal receiverBeforeBalance;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;

    public UndoLog() {
    }

    public UndoLog(String transactionId, Long senderId, BigDecimal senderBeforeBalance, Long receiverId, BigDecimal receiverBeforeBalance, BigDecimal amount, String status) {
        this.transactionId = transactionId;
        this.senderId = senderId;
        this.senderBeforeBalance = senderBeforeBalance;
        this.receiverId = receiverId;
        this.receiverBeforeBalance = receiverBeforeBalance;
        this.amount = amount;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public BigDecimal getSenderBeforeBalance() {
        return senderBeforeBalance;
    }

    public void setSenderBeforeBalance(BigDecimal senderBeforeBalance) {
        this.senderBeforeBalance = senderBeforeBalance;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public BigDecimal getReceiverBeforeBalance() {
        return receiverBeforeBalance;
    }

    public void setReceiverBeforeBalance(BigDecimal receiverBeforeBalance) {
        this.receiverBeforeBalance = receiverBeforeBalance;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
