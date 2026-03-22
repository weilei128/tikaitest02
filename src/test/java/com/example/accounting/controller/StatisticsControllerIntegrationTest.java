package com.example.accounting.controller;

import com.example.accounting.dto.TransactionDTO;
import com.example.accounting.service.TransactionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * StatisticsController 集成测试类
 * 测试统计相关接口
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("StatisticsController 集成测试")
class StatisticsControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransactionService transactionService;

    private static final Long TEST_USER_ID = 1L;
    private static final String USER_ID_KEY = "userId";

    /**
     * 测试用例：获取月度统计
     * 场景：GET请求获取月度收支统计
     */
    @Test
    @DisplayName("测试获取月度统计接口")
    void testGetMonthlyStatistics() throws Exception {
        // 添加测试数据
        TransactionDTO incomeDto = TransactionDTO.builder()
                .amount(new BigDecimal("8000.00"))
                .type("INCOME")
                .category("薪资")
                .remark("本月工资")
                .build();
        transactionService.addTransaction(TEST_USER_ID, incomeDto);

        TransactionDTO expenseDto = TransactionDTO.builder()
                .amount(new BigDecimal("2500.00"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("本月餐饮")
                .build();
        transactionService.addTransaction(TEST_USER_ID, expenseDto);

        mockMvc.perform(MockMvcRequestBuilders.get("/statistics/monthly")
                        .requestAttr(USER_ID_KEY, TEST_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.totalIncome").exists())
                .andExpect(jsonPath("$.data.totalExpense").exists())
                .andExpect(jsonPath("$.data.balance").exists());
    }

    /**
     * 测试用例：获取周统计
     * 场景：GET请求获取本周收支统计
     */
    @Test
    @DisplayName("测试获取周统计接口")
    void testGetWeeklyStatistics() throws Exception {
        // 添加测试数据
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("500.00"))
                .type("EXPENSE")
                .category("购物")
                .remark("购物支出")
                .build();
        transactionService.addTransaction(TEST_USER_ID, dto);

        mockMvc.perform(MockMvcRequestBuilders.get("/statistics/weekly")
                        .requestAttr(USER_ID_KEY, TEST_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.period").exists());
    }
}
