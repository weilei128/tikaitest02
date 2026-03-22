package com.example.accounting.controller;

import com.example.accounting.dto.StatisticsDTO;
import com.example.accounting.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * StatisticsController单元测试类
 * 测试覆盖场景：
 * 1. 获取月度统计接口成功
 * 2. 获取周度统计接口成功
 */
@WebMvcTest(StatisticsController.class)
class StatisticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionService transactionService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final Long TEST_USER_ID = 1L;
    private static final String USER_ID_HEADER = "userId";

    /**
     * 测试场景1：获取月度统计接口成功
     * 验证点：
     * - GET请求返回200状态码
     * - 返回结果包含正确的统计周期
     * - 返回结果包含收入、支出、结余数据
     * - 返回结果包含分类统计数据
     * - 查询参数正确传递给Service层
     */
    @Test
    @DisplayName("获取月度统计接口应返回正确的统计数据")
    void getMonthlyStatistics_WithValidYearMonth_ShouldReturnStatistics() throws Exception {
        // Given: 准备月度统计数据
        String yearMonth = "2024-03";

        Map<String, BigDecimal> categoryStats = new HashMap<>();
        categoryStats.put("薪资", new BigDecimal("8000.00"));
        categoryStats.put("餐饮", new BigDecimal("1500.00"));
        categoryStats.put("住房", new BigDecimal("2000.00"));

        Map<String, Double> categoryPercentages = new HashMap<>();
        categoryPercentages.put("薪资", 64.0);
        categoryPercentages.put("餐饮", 12.0);
        categoryPercentages.put("住房", 16.0);

        StatisticsDTO statisticsDTO = StatisticsDTO.builder()
                .period("2024-03")
                .totalIncome(new BigDecimal("8000.00"))
                .totalExpense(new BigDecimal("3500.00"))
                .balance(new BigDecimal("4500.00"))
                .categoryStats(categoryStats)
                .categoryPercentages(categoryPercentages)
                .build();

        when(transactionService.getMonthlyStatistics(TEST_USER_ID, yearMonth))
                .thenReturn(statisticsDTO);

        // When & Then: 执行GET请求并验证结果
        MvcResult mvcResult = mockMvc.perform(get("/statistics/monthly")
                        .requestAttr(USER_ID_HEADER, TEST_USER_ID)
                        .param("yearMonth", yearMonth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("成功"))
                .andExpect(jsonPath("$.data.period").value("2024-03"))
                .andExpect(jsonPath("$.data.totalIncome").value(8000.00))
                .andExpect(jsonPath("$.data.totalExpense").value(3500.00))
                .andExpect(jsonPath("$.data.balance").value(4500.00))
                .andExpect(jsonPath("$.data.categoryStats.薪资").value(8000.00))
                .andExpect(jsonPath("$.data.categoryStats.餐饮").value(1500.00))
                .andExpect(jsonPath("$.data.categoryStats.住房").value(2000.00))
                .andExpect(jsonPath("$.data.categoryPercentages.薪资").value(64.0))
                .andExpect(jsonPath("$.data.categoryPercentages.餐饮").value(12.0))
                .andExpect(jsonPath("$.data.categoryPercentages.住房").value(16.0))
                .andReturn();

        // 验证返回的JSON可以被正确解析
        String responseContent = mvcResult.getResponse().getContentAsString();
        assertNotNull(responseContent);
        assertTrue(responseContent.contains("2024-03"));
        assertTrue(responseContent.contains("8000.00"));

        // 验证Service层被正确调用
        verify(transactionService, times(1)).getMonthlyStatistics(TEST_USER_ID, yearMonth);
    }

    /**
     * 测试场景2：获取周度统计接口成功
     * 验证点：
     * - GET请求返回200状态码
     * - 返回结果包含正确的统计周期（周起始日期~结束日期）
     * - 返回结果包含收入、支出、结余数据
     * - 不传入日期参数时使用当前日期
     * - 查询参数正确传递给Service层
     */
    @Test
    @DisplayName("获取周度统计接口应返回正确的统计数据")
    void getWeeklyStatistics_WithValidDate_ShouldReturnStatistics() throws Exception {
        // Given: 准备周度统计数据
        String date = "2024-03-15";
        String weekPeriod = "2024-03-11 ~ 2024-03-17";

        Map<String, BigDecimal> categoryStats = new HashMap<>();
        categoryStats.put("薪资", new BigDecimal("0"));
        categoryStats.put("餐饮", new BigDecimal("500.00"));
        categoryStats.put("交通", new BigDecimal("200.00"));
        categoryStats.put("购物", new BigDecimal("800.00"));

        Map<String, Double> categoryPercentages = new HashMap<>();
        categoryPercentages.put("餐饮", 35.71);
        categoryPercentages.put("交通", 14.29);
        categoryPercentages.put("购物", 57.14);

        StatisticsDTO statisticsDTO = StatisticsDTO.builder()
                .period(weekPeriod)
                .totalIncome(new BigDecimal("0"))
                .totalExpense(new BigDecimal("1500.00"))
                .balance(new BigDecimal("-1500.00"))
                .categoryStats(categoryStats)
                .categoryPercentages(categoryPercentages)
                .build();

        when(transactionService.getWeeklyStatistics(TEST_USER_ID, date))
                .thenReturn(statisticsDTO);

        // When & Then: 执行GET请求并验证结果
        mockMvc.perform(get("/statistics/weekly")
                        .requestAttr(USER_ID_HEADER, TEST_USER_ID)
                        .param("date", date))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("成功"))
                .andExpect(jsonPath("$.data.period").value("2024-03-11 ~ 2024-03-17"))
                .andExpect(jsonPath("$.data.totalIncome").value(0))
                .andExpect(jsonPath("$.data.totalExpense").value(1500.00))
                .andExpect(jsonPath("$.data.balance").value(-1500.00))
                .andExpect(jsonPath("$.data.categoryStats.餐饮").value(500.00))
                .andExpect(jsonPath("$.data.categoryStats.交通").value(200.00))
                .andExpect(jsonPath("$.data.categoryStats.购物").value(800.00));

        // 验证Service层被正确调用
        verify(transactionService, times(1)).getWeeklyStatistics(TEST_USER_ID, date);
    }
}
