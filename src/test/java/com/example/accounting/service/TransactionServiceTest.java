package com.example.accounting.service;

import com.example.accounting.common.BusinessException;
import com.example.accounting.dto.PageResult;
import com.example.accounting.dto.StatisticsDTO;
import com.example.accounting.dto.TransactionDTO;
import com.example.accounting.dto.TransactionQueryDTO;
import com.example.accounting.entity.Transaction;
import com.example.accounting.entity.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * TransactionService单元测试类
 * 测试覆盖场景：
 * 1. 添加收入记录成功
 * 2. 更新记录时无权限操作异常
 * 3. 分页查询交易记录
 * 4. 月度统计计算
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private CsvStorageService csvStorageService;

    @InjectMocks
    private TransactionService transactionService;

    private static final Long TEST_USER_ID = 1L;
    private static final Long TEST_TRANSACTION_ID = 100L;

    @BeforeEach
    void setUp() {
        // 初始化测试数据
    }

    /**
     * 测试场景1：添加收入记录成功
     * 验证点：
     * - 正常添加收入记录时返回正确的Transaction对象
     * - 验证CSV存储服务被调用
     * - 验证返回记录的用户ID、金额、类型、分类正确
     */
    @Test
    @DisplayName("添加收入记录成功")
    void addTransaction_WithValidIncomeData_ShouldReturnTransaction() {
        // Given: 准备有效的收入记录DTO
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("5000.00"))
                .type("INCOME")
                .category("薪资")
                .remark("3月份工资")
                .build();

        when(csvStorageService.generateId()).thenReturn(TEST_TRANSACTION_ID);
        doNothing().when(csvStorageService).save(any(Transaction.class));

        // When: 调用添加交易记录方法
        Transaction result = transactionService.addTransaction(TEST_USER_ID, dto);

        // Then: 验证返回结果
        assertNotNull(result);
        assertEquals(TEST_TRANSACTION_ID, result.getId());
        assertEquals(TEST_USER_ID, result.getUserId());
        assertEquals(new BigDecimal("5000.00"), result.getAmount());
        assertEquals(TransactionType.INCOME, result.getType());
        assertEquals("薪资", result.getCategory());
        assertEquals("3月份工资", result.getRemark());
        assertNotNull(result.getCreateTime());
        assertNotNull(result.getUpdateTime());

        // 验证CSV存储服务被调用
        verify(csvStorageService, times(1)).generateId();
        verify(csvStorageService, times(1)).save(any(Transaction.class));
    }

    /**
     * 测试场景2：更新记录时无权限操作异常
     * 验证点：
     * - 当用户尝试更新不属于自己的记录时抛出BusinessException
     * - 验证异常状态码为403
     * - 验证异常消息为"无权操作此记录"
     */
    @Test
    @DisplayName("更新记录时无权限操作应抛出异常")
    void updateTransaction_WithUnauthorizedUser_ShouldThrowBusinessException() {
        // Given: 准备存在但属于其他用户的记录
        Long otherUserId = 2L;
        Transaction existingTransaction = Transaction.builder()
                .id(TEST_TRANSACTION_ID)
                .userId(otherUserId)
                .amount(new BigDecimal("100.00"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .remark("午餐")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        TransactionDTO updateDto = TransactionDTO.builder()
                .amount(new BigDecimal("200.00"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("晚餐")
                .build();

        when(csvStorageService.findById(TEST_TRANSACTION_ID)).thenReturn(Optional.of(existingTransaction));

        // When & Then: 验证抛出业务异常
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            transactionService.updateTransaction(TEST_USER_ID, TEST_TRANSACTION_ID, updateDto);
        });

        assertEquals(403, exception.getCode());
        assertEquals("无权操作此记录", exception.getMessage());

        // 验证CSV存储服务的save方法未被调用
        verify(csvStorageService, never()).save(any(Transaction.class));
    }

    /**
     * 测试场景3：分页查询交易记录
     * 验证点：
     * - 根据查询条件正确过滤记录
     * - 分页参数正确生效
     * - 返回结果包含正确的总记录数和当前页数据
     */
    @Test
    @DisplayName("分页查询交易记录应返回正确结果")
    void queryTransactions_WithPagination_ShouldReturnPagedResult() {
        // Given: 准备多条交易记录
        Transaction transaction1 = Transaction.builder()
                .id(1L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("100.00"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .createTime(LocalDateTime.now().minusDays(1))
                .build();

        Transaction transaction2 = Transaction.builder()
                .id(2L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("5000.00"))
                .type(TransactionType.INCOME)
                .category("薪资")
                .createTime(LocalDateTime.now())
                .build();

        Transaction transaction3 = Transaction.builder()
                .id(3L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("200.00"))
                .type(TransactionType.EXPENSE)
                .category("购物")
                .createTime(LocalDateTime.now().minusDays(2))
                .build();

        List<Transaction> allTransactions = Arrays.asList(transaction1, transaction2, transaction3);

        TransactionQueryDTO queryDTO = TransactionQueryDTO.builder()
                .type("EXPENSE")
                .pageNum(1)
                .pageSize(2)
                .build();

        when(csvStorageService.findByUserId(TEST_USER_ID)).thenReturn(allTransactions);

        // When: 执行分页查询
        PageResult<Transaction> result = transactionService.queryTransactions(TEST_USER_ID, queryDTO);

        // Then: 验证分页结果
        assertNotNull(result);
        assertEquals(2, result.getTotal()); // 只有2条支出记录
        assertEquals(1, result.getPageNum());
        assertEquals(2, result.getPageSize());
        assertEquals(2, result.getList().size()); // 第一页返回2条

        // 验证返回的是支出记录
        result.getList().forEach(t -> assertEquals(TransactionType.EXPENSE, t.getType()));

        // 验证按时间倒序排列
        assertTrue(result.getList().get(0).getCreateTime()
                .isAfter(result.getList().get(1).getCreateTime()));
    }

    /**
     * 测试场景4：月度统计计算
     * 验证点：
     * - 正确计算指定月份的收入总额
     * - 正确计算指定月份的支出总额
     * - 正确计算结余金额
     * - 正确生成分类统计数据
     */
    @Test
    @DisplayName("月度统计应正确计算收支数据")
    void getMonthlyStatistics_WithValidData_ShouldReturnCorrectStatistics() {
        // Given: 准备指定月份的交易记录
        String yearMonth = "2024-03";

        Transaction income1 = Transaction.builder()
                .id(1L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("8000.00"))
                .type(TransactionType.INCOME)
                .category("薪资")
                .createTime(LocalDateTime.of(2024, 3, 15, 10, 0))
                .build();

        Transaction income2 = Transaction.builder()
                .id(2L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("1000.00"))
                .type(TransactionType.INCOME)
                .category("奖金")
                .createTime(LocalDateTime.of(2024, 3, 20, 14, 0))
                .build();

        Transaction expense1 = Transaction.builder()
                .id(3L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("2000.00"))
                .type(TransactionType.EXPENSE)
                .category("住房")
                .createTime(LocalDateTime.of(2024, 3, 5, 9, 0))
                .build();

        Transaction expense2 = Transaction.builder()
                .id(4L)
                .userId(TEST_USER_ID)
                .amount(new BigDecimal("1500.00"))
                .type(TransactionType.EXPENSE)
                .category("餐饮")
                .createTime(LocalDateTime.of(2024, 3, 10, 12, 0))
                .build();

        List<Transaction> allTransactions = Arrays.asList(income1, income2, expense1, expense2);

        when(csvStorageService.findByUserId(TEST_USER_ID)).thenReturn(allTransactions);

        // When: 获取月度统计
        StatisticsDTO result = transactionService.getMonthlyStatistics(TEST_USER_ID, yearMonth);

        // Then: 验证统计结果
        assertNotNull(result);
        assertEquals("2024-03", result.getPeriod());

        // 验证收入总额: 8000 + 1000 = 9000
        assertEquals(new BigDecimal("9000.00"), result.getTotalIncome());

        // 验证支出总额: 2000 + 1500 = 3500
        assertEquals(new BigDecimal("3500.00"), result.getTotalExpense());

        // 验证结余: 9000 - 3500 = 5500
        assertEquals(new BigDecimal("5500.00"), result.getBalance());

        // 验证分类统计
        assertNotNull(result.getCategoryStats());
        assertEquals(new BigDecimal("8000.00"), result.getCategoryStats().get("薪资"));
        assertEquals(new BigDecimal("1000.00"), result.getCategoryStats().get("奖金"));
        assertEquals(new BigDecimal("2000.00"), result.getCategoryStats().get("住房"));
        assertEquals(new BigDecimal("1500.00"), result.getCategoryStats().get("餐饮"));

        // 验证分类百分比
        assertNotNull(result.getCategoryPercentages());
        assertTrue(result.getCategoryPercentages().containsKey("薪资"));
        assertTrue(result.getCategoryPercentages().containsKey("餐饮"));
    }
}
