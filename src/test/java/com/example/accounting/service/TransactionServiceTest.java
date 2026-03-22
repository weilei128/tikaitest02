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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TransactionService 单元测试类
 * 覆盖主要业务场景：增删改查、统计、分类查询等
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("TransactionService 单元测试")
class TransactionServiceTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private CsvStorageService csvStorageService;

    private static final Long TEST_USER_ID = 1L;
    private Transaction testTransaction;

    /**
     * 测试前初始化：清理测试数据并创建一条测试记录
     */
    @BeforeEach
    void setUp() {
        // 清理测试用户的所有数据
        List<Transaction> transactions = csvStorageService.findByUserId(TEST_USER_ID);
        for (Transaction t : transactions) {
            csvStorageService.deleteById(t.getId());
        }

        // 创建测试记录
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("100.00"))
                .type("INCOME")
                .category("薪资")
                .remark("测试收入")
                .build();
        testTransaction = transactionService.addTransaction(TEST_USER_ID, dto);
    }

    /**
     * 测试用例1：添加收入记录
     * 场景：用户添加一条收入记录，验证记录是否正确保存
     */
    @Test
    @DisplayName("测试添加收入记录")
    void testAddIncomeTransaction() {
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("5000.00"))
                .type("INCOME")
                .category("薪资")
                .remark("3月工资")
                .build();

        Transaction result = transactionService.addTransaction(TEST_USER_ID, dto);

        assertNotNull(result.getId());
        assertEquals(TEST_USER_ID, result.getUserId());
        assertEquals(new BigDecimal("5000.00"), result.getAmount());
        assertEquals(TransactionType.INCOME, result.getType());
        assertEquals("薪资", result.getCategory());
        assertEquals("3月工资", result.getRemark());
    }

    /**
     * 测试用例2：添加支出记录
     * 场景：用户添加一条支出记录，验证记录是否正确保存
     */
    @Test
    @DisplayName("测试添加支出记录")
    void testAddExpenseTransaction() {
        TransactionDTO dto = TransactionDTO.builder()
                .amount(new BigDecimal("150.50"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("午餐")
                .build();

        Transaction result = transactionService.addTransaction(TEST_USER_ID, dto);

        assertNotNull(result.getId());
        assertEquals(TEST_USER_ID, result.getUserId());
        assertEquals(new BigDecimal("150.50"), result.getAmount());
        assertEquals(TransactionType.EXPENSE, result.getType());
        assertEquals("餐饮", result.getCategory());
        assertEquals("午餐", result.getRemark());
    }

    /**
     * 测试用例3：根据ID查询记录
     * 场景：用户根据ID查询已存在的记录，验证查询结果正确性
     */
    @Test
    @DisplayName("测试根据ID查询记录")
    void testGetTransactionById() {
        Transaction result = transactionService.getTransaction(TEST_USER_ID, testTransaction.getId());

        assertNotNull(result);
        assertEquals(testTransaction.getId(), result.getId());
        assertEquals(testTransaction.getAmount(), result.getAmount());
        assertEquals(testTransaction.getType(), result.getType());
    }

    /**
     * 测试用例4：更新记录
     * 场景：用户更新已存在的记录，验证更新是否生效
     */
    @Test
    @DisplayName("测试更新记录")
    void testUpdateTransaction() {
        TransactionDTO updateDto = TransactionDTO.builder()
                .amount(new BigDecimal("200.00"))
                .type("EXPENSE")
                .category("购物")
                .remark("更新后的备注")
                .build();

        Transaction updated = transactionService.updateTransaction(TEST_USER_ID, testTransaction.getId(), updateDto);

        assertEquals(testTransaction.getId(), updated.getId());
        assertEquals(new BigDecimal("200.00"), updated.getAmount());
        assertEquals(TransactionType.EXPENSE, updated.getType());
        assertEquals("购物", updated.getCategory());
        assertEquals("更新后的备注", updated.getRemark());
    }

    /**
     * 测试用例5：删除记录
     * 场景：用户删除一条记录，验证记录是否被移除
     */
    @Test
    @DisplayName("测试删除记录")
    void testDeleteTransaction() {
        transactionService.deleteTransaction(TEST_USER_ID, testTransaction.getId());

        // 验证记录已删除
        assertThrows(BusinessException.class,
                () -> transactionService.getTransaction(TEST_USER_ID, testTransaction.getId()));
    }

    /**
     * 测试用例6：分页查询记录
     * 场景：用户分页查询记录，验证分页结果正确性
     */
    @Test
    @DisplayName("测试分页查询记录")
    void testQueryTransactions() {
        // 添加多条测试数据
        for (int i = 0; i < 15; i++) {
            TransactionDTO dto = TransactionDTO.builder()
                    .amount(new BigDecimal("100.00").add(new BigDecimal(i)))
                    .type(i % 2 == 0 ? "INCOME" : "EXPENSE")
                    .category(i % 2 == 0 ? "薪资" : "餐饮")
                    .remark("测试记录" + i)
                    .build();
            transactionService.addTransaction(TEST_USER_ID, dto);
        }

        TransactionQueryDTO queryDTO = TransactionQueryDTO.builder()
                .pageNum(1)
                .pageSize(10)
                .build();

        PageResult<Transaction> result = transactionService.queryTransactions(TEST_USER_ID, queryDTO);

        assertNotNull(result);
        assertEquals(16, result.getTotal()); // 15条新记录 + 1条初始化记录
        assertEquals(10, result.getList().size());
        assertEquals(1, result.getPageNum());
        assertEquals(10, result.getPageSize());
    }

    /**
     * 测试用例7：获取月度统计
     * 场景：用户获取本月收支统计，验证统计数据正确性
     */
    @Test
    @DisplayName("测试获取月度统计")
    void testGetMonthlyStatistics() {
        // 添加测试数据
        TransactionDTO incomeDto = TransactionDTO.builder()
                .amount(new BigDecimal("10000.00"))
                .type("INCOME")
                .category("薪资")
                .remark("工资收入")
                .build();
        transactionService.addTransaction(TEST_USER_ID, incomeDto);

        TransactionDTO expenseDto = TransactionDTO.builder()
                .amount(new BigDecimal("3000.00"))
                .type("EXPENSE")
                .category("餐饮")
                .remark("餐饮支出")
                .build();
        transactionService.addTransaction(TEST_USER_ID, expenseDto);

        StatisticsDTO statistics = transactionService.getMonthlyStatistics(TEST_USER_ID, null);

        assertNotNull(statistics);
        assertNotNull(statistics.getPeriod());
        assertTrue(statistics.getTotalIncome().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(statistics.getTotalExpense().compareTo(BigDecimal.ZERO) > 0);
        assertNotNull(statistics.getBalance());
        assertNotNull(statistics.getCategoryStats());
        assertNotNull(statistics.getCategoryPercentages());
    }

    /**
     * 测试用例8：根据类型获取分类列表
     * 场景：用户根据收支类型获取对应的分类列表，验证返回结果正确性
     */
    @Test
    @DisplayName("测试根据类型获取分类列表")
    void testGetCategoriesByType() {
        // 获取所有分类
        List<String> allCategories = transactionService.getCategoriesByType(null);
        assertNotNull(allCategories);
        assertFalse(allCategories.isEmpty());

        // 获取收入分类
        List<String> incomeCategories = transactionService.getCategoriesByType("INCOME");
        assertNotNull(incomeCategories);
        assertFalse(incomeCategories.isEmpty());
        assertTrue(incomeCategories.contains("薪资"));

        // 获取支出分类
        List<String> expenseCategories = transactionService.getCategoriesByType("EXPENSE");
        assertNotNull(expenseCategories);
        assertFalse(expenseCategories.isEmpty());
        assertTrue(expenseCategories.contains("餐饮"));
    }

    /**
     * 附加测试：测试无效类型的分类查询
     */
    @Test
    @DisplayName("测试查询不存在的记录抛出异常")
    void testGetNonExistentTransaction() {
        assertThrows(BusinessException.class,
                () -> transactionService.getTransaction(TEST_USER_ID, 99999L));
    }

    /**
     * 附加测试：测试其他用户的记录访问权限
     */
    @Test
    @DisplayName("测试无权限访问其他用户记录")
    void testAccessOtherUserTransaction() {
        Long otherUserId = 999L;
        assertThrows(BusinessException.class,
                () -> transactionService.getTransaction(otherUserId, testTransaction.getId()));
    }
}
