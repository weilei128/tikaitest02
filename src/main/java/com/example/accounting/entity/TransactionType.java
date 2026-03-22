package com.example.accounting.entity;

import lombok.Getter;

@Getter
public enum TransactionType {
    INCOME("收入"),
    EXPENSE("支出");

    private final String description;

    TransactionType(String description) {
        this.description = description;
    }

    public static boolean isValid(String type) {
        try {
            TransactionType.valueOf(type.toUpperCase());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
