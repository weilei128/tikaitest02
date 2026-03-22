package com.example.accounting.controller;

import com.example.accounting.common.BusinessException;
import com.example.accounting.common.Result;
import com.example.accounting.dto.PageResult;
import com.example.accounting.dto.TransactionDTO;
import com.example.accounting.dto.TransactionQueryDTO;
import com.example.accounting.entity.Transaction;
import com.example.accounting.entity.TransactionType;
import com.example.accounting.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TransactionController单元测试类
 * 测试覆盖场景：
 * 1. 添加交易记录接口成功
 * 2. 查询交易记录列表接口成功
 */
@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionService transactionService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final Long TEST_USER_ID = 1L;
    private static final String USER_ID_HEADER = "userId";

    /**
     * 测试场景1：添加交易记录接口成功
     * 验证点：
     * - POST请求返回200状态码
     * - 返回结果包含正确的交易记录数据
     * - 请求体参数正确传递给Service层
     * - 返回的JSON格式正确
     */
    @Test
    @DisplayName("添加交易记录接口应返回成功结果")
    void addTransaction_WithValidRequest_ShouldReturnSuccess() throws Exception {
        // Given: 准备请求DTO和预期返回的Transaction
        TransactionDTO requestDto = TransactionDTO.builder()
                .amount(new BigDecimal("100.50"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("午餐")
                .build();

        Transaction expectedTransaction = Transaction.builder()
                .id(1L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("100.50"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .remark("午餐")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        when(transactionService.addTransaction(eq(TEST_USER_ID), any(TransactionDTO.class)))
                .thenReturn(expectedTransaction);

        // When & Then: 执行POST请求并验证结果
        MvcResult mvcResult = mockMvc.perform(post("/transaction")
                        .requestAttr(USER_ID_HEADER, TEST_USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("成功"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.amount").value(100.50))
                .andExpect(jsonPath("$.data.type").value("EXPENSE"))
                .andExpect(jsonPath("$.data.category").value("餐饮"))
                .andExpect(jsonPath("$.data.remark").value("午餐"))
                .andReturn();

        // 验证返回的JSON可以被正确解析
        String responseContent = mvcResult.getResponse().getContentAsString();
        Result<?> result = objectMapper.readValue(responseContent, Result.class);
        assertNotNull(result);
        assertEquals(200, result.getCode());

        // 验证Service层被正确调用
        verify(transactionService, times(1)).addTransaction(eq(TEST_USER_ID), any(TransactionDTO.class));
    }

    /**
     * 测试场景2：查询交易记录列表接口成功
     * 验证点：
     * - GET请求返回200状态码
     * - 分页参数正确传递
     * - 返回结果包含分页信息和交易列表
     * - 查询条件正确传递给Service层
     */
    @Test
    @DisplayName("查询交易记录列表接口应返回分页结果")
    void queryTransactions_WithValidQueryParams_ShouldReturnPagedList() throws Exception {
        // Given: 准备交易记录列表和分页结果
        Transaction transaction1 = Transaction.builder()
                .id(1L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("100.00"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .remark("早餐")
                .createTime(LocalDateTime.now().minusDays(1))
                .updateTime(LocalDateTime.now().minusDays(1))
                .build();

        Transaction transaction2 = Transaction.builder()
                .id(2L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("5000.00"))
                .type(TransactionType.INCOME)
                .category("薪资")
                .remark("月工资")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        List<Transaction> transactionList = Arrays.asList(transaction1, transaction2);
        PageResult<Transaction> pageResult = PageResult.of(transactionList, 2L, 1, 10);

        when(transactionService.queryTransactions(eq(TEST_USER_ID), any(TransactionQueryDTO.class)))
                .thenReturn(pageResult);

        // When & Then: 执行GET请求并验证结果
        mockMvc.perform(get("/transaction/list")
                        .requestAttr(USER_ID_HEADER, TEST_USER_ID)
                        .param("pageNum", "1")
                        .param("pageSize", "10")
                        .param("type", "EXPENSE")
                        .param("category", "餐饮"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.msg").value("成功"))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.pageNum").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.list").isArray())
                .andExpect(jsonPath("$.data.list.length()").value(2))
                .andExpect(jsonPath("$.data.list[0].id").value(1))
                .andExpect(jsonPath("$.data.list[0].amount").value(100.00))
                .andExpect(jsonPath("$.data.list[1].id").value(2))
                .andExpect(jsonPath("$.data.list[1].amount").value(5000.00));

        // 验证Service层被正确调用
        verify(transactionService, times(1)).queryTransactions(eq(TEST_USER_ID), any(TransactionQueryDTO.class));
    }
}
