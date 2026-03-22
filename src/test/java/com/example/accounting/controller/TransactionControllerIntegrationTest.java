package com.example.accounting.controller;

import com.example.accounting.dto.TransactionDTO;
import com.example.accounting.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TransactionController 集成测试类
 * 测试Controller层接口的请求处理和响应
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("TransactionController 集成测试")
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionService transactionService;

    private static final Long TEST_USER_ID = 1L;
    private static final String USER_ID_KEY = "userId";

    /**
     * 测试用例：添加记录接口
     * 场景：POST请求添加收支记录
     */
    @Test
    @DisplayName("测试添加记录接口")
    void testAddTransaction() throws Exception {
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("200.00"))
                .type("INCOME")
                .category("薪资")
                .remark("测试工资收入")
                .build();

        mockMvc.perform(MockMvcRequestBuilders.post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr(USER_ID_KEY, TEST_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.amount").value(200.00))
                .andExpect(jsonPath("$.data.type").value("INCOME"));
    }

    /**
     * 测试用例：查询记录列表接口
     * 场景：GET请求查询分页记录
     */
    @Test
    @DisplayName("测试查询记录列表接口")
    void testQueryTransactions() throws Exception {
        // 先添加一条测试数据
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("150.00"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("晚餐")
                .build();
        transactionService.addTransaction(TEST_USER_ID, dto);

        mockMvc.perform(MockMvcRequestBuilders.get("/transaction/list")
                        .param("pageNum", "1")
                        .param("pageSize", "10")
                        .requestAttr(USER_ID_KEY, TEST_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.list").isArray());
    }

    /**
     * 测试用例：获取分类列表接口
     * 场景：GET请求获取所有分类
     */
    @Test
    @DisplayName("测试获取分类列表接口")
    void testGetCategories() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/transaction/categories")
                        .param("type", "INCOME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0]").exists());
    }

    /**
     * 测试用例：参数校验失败
     * 场景：提交无效数据（金额为负数）
     */
    @Test
    @DisplayName("测试参数校验失败场景")
    void testAddTransactionWithInvalidData() throws Exception {
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("-100.00")) // 无效：金额为负
                .type("INCOME")
                .category("薪资")
                .build();

        mockMvc.perform(MockMvcRequestBuilders.post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr(USER_ID_KEY, TEST_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    /**
     * 测试用例：未登录访问
     * 场景：请求未携带用户信息，应返回401
     */
    @Test
    @DisplayName("测试未登录访问受保护接口")
    void testAccessWithoutLogin() throws Exception {
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("100.00"))
                .type("INCOME")
                .category("工资")
                .build();

        mockMvc.perform(MockMvcRequestBuilders.post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));
    }
}
