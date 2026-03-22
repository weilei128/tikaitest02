package com.example.accounting.controller;

import com.example.accounting.common.BusinessException;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionService transactionService;

    private static final Long USER_ID = 1L;
    private static final Long TRANSACTION_ID = 100L;

    private Transaction testTransaction;
    private TransactionDTO testTransactionDTO;

    @BeforeEach
    void setUp() {
        testTransaction = Transaction.builder()
                .id(TRANSACTION_ID)
                .userId(USER_ID)
                .amount(new BigDecimal("100.00"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .remark("午餐")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        testTransactionDTO = TransactionDTO.builder()
                .amount(new BigDecimal("100.00"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("午餐")
                .build();
    }

    @Test
    @DisplayName("添加交易记录 - 成功场景")
    void addTransaction_Success() throws Exception {
        when(transactionService.addTransaction(eq(USER_ID), any(TransactionDTO.class)))
                .thenReturn(testTransaction);

        mockMvc.perform(post("/transaction")
                        .requestAttr("userId", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testTransactionDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(TRANSACTION_ID))
                .andExpect(jsonPath("$.data.amount").value(100.00))
                .andExpect(jsonPath("$.data.category").value("餐饮"));

        verify(transactionService, times(1)).addTransaction(eq(USER_ID), any(TransactionDTO.class));
    }

    @Test
    @DisplayName("添加交易记录 - 参数校验失败（金额为空）")
    void addTransaction_ValidationFail_AmountNull() throws Exception {
        TransactionDTO invalidDTO = TransactionDTO.builder()
                .type("EXPENSE")
                .category("餐饮")
                .build();

        mockMvc.perform(post("/transaction")
                        .requestAttr("userId", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDTO)))
                .andExpect(status().isBadRequest());

        verify(transactionService, never()).addTransaction(any(), any());
    }

    @Test
    @DisplayName("更新交易记录 - 成功场景")
    void updateTransaction_Success() throws Exception {
        Transaction updatedTransaction = Transaction.builder()
                .id(TRANSACTION_ID)
                .userId(USER_ID)
                .amount(new BigDecimal("200.00"))
                .type(TransactionType.EXPENSE)
                .category("购物")
                .remark("超市购物")
                .createTime(testTransaction.getCreateTime())
                .updateTime(LocalDateTime.now())
                .build();

        when(transactionService.updateTransaction(eq(USER_ID), eq(TRANSACTION_ID), any(TransactionDTO.class)))
                .thenReturn(updatedTransaction);

        TransactionDTO updateDTO = TransactionDTO.builder()
                .amount(new BigDecimal("200.00"))
                .type("EXPENSE")
                .category("购物")
                .remark("超市购物")
                .build();

        mockMvc.perform(put("/transaction/{id}", TRANSACTION_ID)
                        .requestAttr("userId", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.amount").value(200.00))
                .andExpect(jsonPath("$.data.category").value("购物"));

        verify(transactionService, times(1)).updateTransaction(eq(USER_ID), eq(TRANSACTION_ID), any(TransactionDTO.class));
    }

    @Test
    @DisplayName("更新交易记录 - 记录不存在")
    void updateTransaction_RecordNotFound() throws Exception {
        when(transactionService.updateTransaction(eq(USER_ID), eq(999L), any(TransactionDTO.class)))
                .thenThrow(new BusinessException(404, "记录不存在"));

        mockMvc.perform(put("/transaction/{id}", 999L)
                        .requestAttr("userId", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testTransactionDTO)))
                .andExpect(status().isNotFound());

        verify(transactionService, times(1)).updateTransaction(eq(USER_ID), eq(999L), any(TransactionDTO.class));
    }

    @Test
    @DisplayName("删除交易记录 - 成功场景")
    void deleteTransaction_Success() throws Exception {
        doNothing().when(transactionService).deleteTransaction(USER_ID, TRANSACTION_ID);

        mockMvc.perform(delete("/transaction/{id}", TRANSACTION_ID)
                        .requestAttr("userId", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(transactionService, times(1)).deleteTransaction(USER_ID, TRANSACTION_ID);
    }

    @Test
    @DisplayName("删除交易记录 - 无权限删除他人记录")
    void deleteTransaction_NoPermission() throws Exception {
        doThrow(new BusinessException(403, "无权操作此记录"))
                .when(transactionService).deleteTransaction(USER_ID, 999L);

        mockMvc.perform(delete("/transaction/{id}", 999L)
                        .requestAttr("userId", USER_ID))
                .andExpect(status().isForbidden());

        verify(transactionService, times(1)).deleteTransaction(USER_ID, 999L);
    }

    @Test
    @DisplayName("查询单条交易记录 - 成功场景")
    void getTransaction_Success() throws Exception {
        when(transactionService.getTransaction(USER_ID, TRANSACTION_ID))
                .thenReturn(testTransaction);

        mockMvc.perform(get("/transaction/{id}", TRANSACTION_ID)
                        .requestAttr("userId", USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(TRANSACTION_ID))
                .andExpect(jsonPath("$.data.category").value("餐饮"));

        verify(transactionService, times(1)).getTransaction(USER_ID, TRANSACTION_ID);
    }

    @Test
    @DisplayName("分页查询交易列表 - 成功场景")
    void queryTransactions_Success() throws Exception {
        Transaction transaction1 = Transaction.builder()
                .id(1L)
                .userId(USER_ID)
                .amount(new BigDecimal("50.00"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .createTime(LocalDateTime.now())
                .build();

        Transaction transaction2 = Transaction.builder()
                .id(2L)
                .userId(USER_ID)
                .amount(new BigDecimal("100.00"))
                .type(TransactionType.INCOME)
                .category("薪资")
                .createTime(LocalDateTime.now())
                .build();

        PageResult<Transaction> pageResult = PageResult.of(
                Arrays.asList(transaction1, transaction2),
                2L,
                1,
                10
        );

        when(transactionService.queryTransactions(eq(USER_ID), any(TransactionQueryDTO.class)))
                .thenReturn(pageResult);

        mockMvc.perform(get("/transaction/list")
                        .requestAttr("userId", USER_ID)
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list").isArray())
                .andExpect(jsonPath("$.data.list.length()").value(2));

        verify(transactionService, times(1)).queryTransactions(eq(USER_ID), any(TransactionQueryDTO.class));
    }

    @Test
    @DisplayName("获取分类列表 - 按类型筛选")
    void getCategories_ByType() throws Exception {
        when(transactionService.getCategoriesByType("INCOME"))
                .thenReturn(Arrays.asList("薪资", "奖金", "投资收益", "兼职", "其他收入"));

        mockMvc.perform(get("/transaction/categories")
                        .param("type", "INCOME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(5));

        verify(transactionService, times(1)).getCategoriesByType("INCOME");
    }

    @Test
    @DisplayName("用户未登录 - 抛出异常")
    void addTransaction_UserNotLoggedIn() throws Exception {
        mockMvc.perform(post("/transaction")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testTransactionDTO)))
                .andExpect(status().isBadRequest());

        verify(transactionService, never()).addTransaction(any(), any());
    }
}
