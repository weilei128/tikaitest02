package com.example.accounting.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    private Long id;

    private Long userId;

    private BigDecimal amount;

    private TransactionType type;

    private String category;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
