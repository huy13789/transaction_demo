package com.example.receiver.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    private Long id;
    
    private String ownerName;
    private BigDecimal activeBalance;
    private BigDecimal frozenBalance;

    public Account() {
    }

    public Account(Long id, String ownerName, BigDecimal activeBalance, BigDecimal frozenBalance) {
        this.id = id;
        this.ownerName = ownerName;
        this.activeBalance = activeBalance;
        this.frozenBalance = frozenBalance;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public BigDecimal getActiveBalance() {
        return activeBalance;
    }

    public void setActiveBalance(BigDecimal activeBalance) {
        this.activeBalance = activeBalance;
    }

    public BigDecimal getFrozenBalance() {
        return frozenBalance;
    }

    public void setFrozenBalance(BigDecimal frozenBalance) {
        this.frozenBalance = frozenBalance;
    }

    public void freezeMoney(BigDecimal amount) {
        if (this.activeBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Không đủ số dư khả dụng để đóng băng! (Số dư: " + this.activeBalance + ", Cần: " + amount + ")");
        }
        this.activeBalance = this.activeBalance.subtract(amount);
        this.frozenBalance = this.frozenBalance.add(amount);
    }

    public void confirmFreeze(BigDecimal amount) {
        if (this.frozenBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Số dư đóng băng không đủ!");
        }
        this.frozenBalance = this.frozenBalance.subtract(amount);
    }

    public void cancelFreeze(BigDecimal amount) {
        if (this.frozenBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Số dư đóng băng không đủ!");
        }
        this.frozenBalance = this.frozenBalance.subtract(amount);
        this.activeBalance = this.activeBalance.add(amount);
    }

    public void deductDirect(BigDecimal amount) {
        if (this.activeBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Số dư khả dụng không đủ!");
        }
        this.activeBalance = this.activeBalance.subtract(amount);
    }

    public void addDirect(BigDecimal amount) {
        this.activeBalance = this.activeBalance.add(amount);
    }
}
