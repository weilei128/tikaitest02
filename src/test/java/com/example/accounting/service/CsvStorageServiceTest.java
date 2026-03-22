package com.example.accounting.service;

import com.example.accounting.entity.Transaction;
import com.example.accounting.entity.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CsvStorageService 单元测试类
 * 测试CSV数据存储功能
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("CsvStorageService 单元测试")
class CsvStorageServiceTest {

    @Autowired
    private CsvStorageService csvStorageService;

    private Transaction testTransaction;

    @BeforeEach
    void setUp() {
        // 创建测试交易记录
        testTransaction = Transaction.builder()
                .id(csvStorageService.generateId())
                .userId(1L)
                .amount(new BigDecimal("100.00"))
                .type(TransactionType.INCOME)
                .category("薪资")
                .remark("测试")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("测试保存交易记录")
    void testSaveTransaction() {
        csvStorageService.save(testTransaction);

        Optional<Transaction> found = csvStorageService.findById(testTransaction.getId());
        assertTrue(found.isPresent());
        assertEquals(testTransaction.getId(), found.get().getId());
        assertEquals(testTransaction.getAmount(), found.get().getAmount());
    }

    @Test
    @DisplayName("测试根据ID查询")
    void testFindById() {
        csvStorageService.save(testTransaction);

        Optional<Transaction> found = csvStorageService.findById(testTransaction.getId());
        assertTrue(found.isPresent());
        assertEquals(testTransaction.getUserId(), found.get().getUserId());
    }

    @Test
    @DisplayName("测试根据用户ID查询")
    void testFindByUserId() {
        csvStorageService.save(testTransaction);

        List<Transaction> transactions = csvStorageService.findByUserId(1L);
        assertFalse(transactions.isEmpty());
        assertTrue(transactions.stream()
                .anyMatch(t -> t.getId().equals(testTransaction.getId())));
    }

    @Test
    @DisplayName("测试删除记录")
    void testDeleteById() {
        csvStorageService.save(testTransaction);

        csvStorageService.deleteById(testTransaction.getId());

        Optional<Transaction> found = csvStorageService.findById(testTransaction.getId());
        assertFalse(found.isPresent());
    }

    @Test
    @DisplayName("测试查询所有记录")
    void testFindAll() {
        csvStorageService.save(testTransaction);

        List<Transaction> all = csvStorageService.findAll();
        assertNotNull(all);
    }

    @Test
    @DisplayName("测试ID生成器")
    void testGenerateId() {
        Long id1 = csvStorageService.generateId();
        Long id2 = csvStorageService.generateId();

        assertNotNull(id1);
        assertNotNull(id2);
        assertTrue(id2 > id1);
    }

    @Test
    @DisplayName("测试更新记录")
    void testUpdateTransaction() {
        csvStorageService.save(testTransaction);

        Transaction updated = Transaction.builder()
                .id(testTransaction.getId())
                .userId(testTransaction.getUserId())
                .amount(new BigDecimal("200.00")) // 修改金额
                .type(testTransaction.getType())
                .category(testTransaction.getCategory())
                .remark("更新后")
                .createTime(testTransaction.getCreateTime())
                .updateTime(LocalDateTime.now())
                .build();

        csvStorageService.save(updated);

        Optional<Transaction> found = csvStorageService.findById(testTransaction.getId());
        assertTrue(found.isPresent());
        assertEquals(new BigDecimal("200.00"), found.get().getAmount());
        assertEquals("更新后", found.get().getRemark());
    }

    @Test
    @DisplayName("测试查询不存在的ID")
    void testFindByNonExistentId() {
        Optional<Transaction> found = csvStorageService.findById(99999L);
        assertFalse(found.isPresent());
    }
}
