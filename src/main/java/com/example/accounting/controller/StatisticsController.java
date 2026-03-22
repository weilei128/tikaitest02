package com.example.accounting.controller;

import com.example.accounting.common.BusinessException;
import com.example.accounting.common.Result;
import com.example.accounting.dto.StatisticsDTO;
import com.example.accounting.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@Slf4j
@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final TransactionService transactionService;

    private static final String USER_ID_KEY = "userId";

    @GetMapping("/monthly")
    public Result<StatisticsDTO> getMonthlyStatistics(
            @RequestParam(required = false) String yearMonth,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        StatisticsDTO statistics = transactionService.getMonthlyStatistics(userId, yearMonth);
        return Result.success(statistics);
    }

    @GetMapping("/weekly")
    public Result<StatisticsDTO> getWeeklyStatistics(
            @RequestParam(required = false) String date,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        StatisticsDTO statistics = transactionService.getWeeklyStatistics(userId, date);
        return Result.success(statistics);
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        Object userId = request.getAttribute(USER_ID_KEY);
        if (userId == null) {
            throw new BusinessException(401, "用户未登录");
        }
        return Long.valueOf(userId.toString());
    }
}
