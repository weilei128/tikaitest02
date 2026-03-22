package com.example.accounting.entity;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Getter
public enum Category {
    // 收入分类
    SALARY("薪资", TransactionType.INCOME),
    BONUS("奖金", TransactionType.INCOME),
    INVESTMENT("投资收益", TransactionType.INCOME),
    PART_TIME("兼职", TransactionType.INCOME),
    OTHER_INCOME("其他收入", TransactionType.INCOME),

    // 支出分类
    FOOD("餐饮", TransactionType.EXPENSE),
    SHOPPING("购物", TransactionType.EXPENSE),
    TRANSPORT("交通", TransactionType.EXPENSE),
    ENTERTAINMENT("娱乐", TransactionType.EXPENSE),
    HOUSING("住房", TransactionType.EXPENSE),
    MEDICAL("医疗", TransactionType.EXPENSE),
    EDUCATION("教育", TransactionType.EXPENSE),
    OTHER_EXPENSE("其他支出", TransactionType.EXPENSE);

    private final String name;
    private final TransactionType type;

    Category(String name, TransactionType type) {
        this.name = name;
        this.type = type;
    }

    public static boolean isValid(String categoryName) {
        return Arrays.stream(values())
                .anyMatch(c -> c.name.equals(categoryName));
    }

    public static boolean isValidForType(String categoryName, TransactionType type) {
        return Arrays.stream(values())
                .anyMatch(c -> c.name.equals(categoryName) && c.type == type);
    }

    public static List<String> getCategoriesByType(TransactionType type) {
        return Arrays.stream(values())
                .filter(c -> c.type == type)
                .map(Category::getName)
                .collect(Collectors.toList());
    }
}
