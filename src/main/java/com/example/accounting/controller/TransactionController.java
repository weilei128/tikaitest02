package com.example.accounting.controller;

import com.example.accounting.common.BusinessException;
import com.example.accounting.common.Result;
import com.example.accounting.dto.PageResult;
import com.example.accounting.dto.TransactionDTO;
import com.example.accounting.dto.TransactionQueryDTO;
import com.example.accounting.entity.Transaction;
import com.example.accounting.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/transaction")
@RequiredArgsConstructor
@Validated
public class TransactionController {

    private final TransactionService transactionService;

    private static final String USER_ID_KEY = "userId";

    @PostMapping
    public Result<Transaction> addTransaction(
            @Valid @RequestBody TransactionDTO dto,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        Transaction transaction = transactionService.addTransaction(userId, dto);
        return Result.success(transaction);
    }

    @PutMapping("/{id}")
    public Result<Transaction> updateTransaction(
            @PathVariable Long id,
            @Valid @RequestBody TransactionDTO dto,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        Transaction transaction = transactionService.updateTransaction(userId, id, dto);
        return Result.success(transaction);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTransaction(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        transactionService.deleteTransaction(userId, id);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<Transaction> getTransaction(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        Transaction transaction = transactionService.getTransaction(userId, id);
        return Result.success(transaction);
    }

    @GetMapping("/list")
    public Result<PageResult<Transaction>> queryTransactions(
            @Valid TransactionQueryDTO queryDTO,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        PageResult<Transaction> result = transactionService.queryTransactions(userId, queryDTO);
        return Result.success(result);
    }

    @GetMapping("/categories")
    public Result<List<String>> getCategories(@RequestParam(required = false) String type) {
        List<String> categories = transactionService.getCategoriesByType(type);
        return Result.success(categories);
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        Object userId = request.getAttribute(USER_ID_KEY);
        if (userId == null) {
            throw new BusinessException(401, "用户未登录");
        }
        return Long.valueOf(userId.toString());
    }
}
