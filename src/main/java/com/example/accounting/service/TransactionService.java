package com.example.accounting.service;

import com.example.accounting.common.BusinessException;
import com.example.accounting.dto.*;
import com.example.accounting.entity.Category;
import com.example.accounting.entity.Transaction;
import com.example.accounting.entity.TransactionType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final CsvStorageService csvStorageService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public Transaction addTransaction(Long userId, TransactionDTO dto) {
        validateTransaction(dto);

        Transaction transaction = Transaction.builder()
                .id(csvStorageService.generateId())
                .userId(userId)
                .amount(dto.getAmount())
                .type(TransactionType.valueOf(dto.getType().toUpperCase()))
                .category(dto.getCategory())
                .remark(dto.getRemark())
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        csvStorageService.save(transaction);
        log.info("添加收支记录成功: userId={}, id={}", userId, transaction.getId());
        return transaction;
    }

    public Transaction updateTransaction(Long userId, Long id, TransactionDTO dto) {
        Transaction transaction = csvStorageService.findById(id)
                .orElseThrow(() -> new BusinessException(404, "记录不存在"));

        if (!transaction.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此记录");
        }

        validateTransaction(dto);

        transaction.setAmount(dto.getAmount());
        transaction.setType(TransactionType.valueOf(dto.getType().toUpperCase()));
        transaction.setCategory(dto.getCategory());
        transaction.setRemark(dto.getRemark());
        transaction.setUpdateTime(LocalDateTime.now());

        csvStorageService.save(transaction);
        log.info("更新收支记录成功: userId={}, id={}", userId, id);
        return transaction;
    }

    public void deleteTransaction(Long userId, Long id) {
        Transaction transaction = csvStorageService.findById(id)
                .orElseThrow(() -> new BusinessException(404, "记录不存在"));

        if (!transaction.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此记录");
        }

        csvStorageService.deleteById(id);
        log.info("删除收支记录成功: userId={}, id={}", userId, id);
    }

    public Transaction getTransaction(Long userId, Long id) {
        Transaction transaction = csvStorageService.findById(id)
                .orElseThrow(() -> new BusinessException(404, "记录不存在"));

        if (!transaction.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权查看此记录");
        }

        return transaction;
    }

    public PageResult<Transaction> queryTransactions(Long userId, TransactionQueryDTO queryDTO) {
        List<Transaction> allTransactions = csvStorageService.findByUserId(userId);

        List<Transaction> filtered = allTransactions.stream()
                .filter(t -> filterByTimeRange(t, queryDTO.getStartTime(), queryDTO.getEndTime()))
                .filter(t -> filterByType(t, queryDTO.getType()))
                .filter(t -> filterByCategory(t, queryDTO.getCategory()))
                .sorted(Comparator.comparing(Transaction::getCreateTime).reversed())
                .collect(Collectors.toList());

        int total = filtered.size();
        int pageNum = queryDTO.getPageNum();
        int pageSize = queryDTO.getPageSize();

        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<Transaction> pageList = fromIndex < total ? filtered.subList(fromIndex, toIndex) : new ArrayList<>();

        return PageResult.of(pageList, (long) total, pageNum, pageSize);
    }

    public StatisticsDTO getMonthlyStatistics(Long userId, String yearMonth) {
        LocalDate targetMonth;
        if (yearMonth == null || yearMonth.isEmpty()) {
            targetMonth = LocalDate.now();
        } else {
            targetMonth = LocalDate.parse(yearMonth + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        }

        LocalDateTime startOfMonth = targetMonth.withDayOfMonth(1).atStartOfDay();
        LocalDateTime endOfMonth = targetMonth.with(TemporalAdjusters.lastDayOfMonth()).atTime(23, 59, 59);

        return calculateStatistics(userId, startOfMonth, endOfMonth, targetMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")));
    }

    public StatisticsDTO getWeeklyStatistics(Long userId, String date) {
        LocalDate targetDate;
        if (date == null || date.isEmpty()) {
            targetDate = LocalDate.now();
        } else {
            targetDate = LocalDate.parse(date, DATE_FORMATTER);
        }

        LocalDate startOfWeek = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate endOfWeek = targetDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        LocalDateTime startDateTime = startOfWeek.atStartOfDay();
        LocalDateTime endDateTime = endOfWeek.atTime(23, 59, 59);

        String period = startOfWeek.format(DATE_FORMATTER) + " ~ " + endOfWeek.format(DATE_FORMATTER);
        return calculateStatistics(userId, startDateTime, endDateTime, period);
    }

    private StatisticsDTO calculateStatistics(Long userId, LocalDateTime start, LocalDateTime end, String period) {
        List<Transaction> transactions = csvStorageService.findByUserId(userId).stream()
                .filter(t -> !t.getCreateTime().isBefore(start) && !t.getCreateTime().isAfter(end))
                .collect(Collectors.toList());

        BigDecimal totalIncome = transactions.stream()
                .filter(t -> t.getType() == TransactionType.INCOME)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = transactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> categoryStats = transactions.stream()
                .collect(Collectors.groupingBy(
                        Transaction::getCategory,
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)
                ));

        BigDecimal total = totalIncome.add(totalExpense);
        Map<String, Double> categoryPercentages = new HashMap<>();
        if (total.compareTo(BigDecimal.ZERO) > 0) {
            categoryPercentages = categoryStats.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> e.getValue().multiply(new BigDecimal("100"))
                                    .divide(total, 2, RoundingMode.HALF_UP)
                                    .doubleValue()
                    ));
        }

        return StatisticsDTO.builder()
                .period(period)
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .balance(totalIncome.subtract(totalExpense))
                .categoryStats(categoryStats)
                .categoryPercentages(categoryPercentages)
                .build();
    }

    private void validateTransaction(TransactionDTO dto) {
        if (!TransactionType.isValid(dto.getType())) {
            throw new BusinessException(400, "无效的类型，只能是 INCOME 或 EXPENSE");
        }

        TransactionType type = TransactionType.valueOf(dto.getType().toUpperCase());
        if (!Category.isValidForType(dto.getCategory(), type)) {
            throw new BusinessException(400, "分类 '" + dto.getCategory() + "' 不适用于类型 '" + type.getDescription() + "'");
        }
    }

    private boolean filterByTimeRange(Transaction t, String startTime, String endTime) {
        if (startTime == null && endTime == null) {
            return true;
        }

        LocalDateTime createTime = t.getCreateTime();

        if (startTime != null && !startTime.isEmpty()) {
            LocalDateTime start = LocalDateTime.parse(startTime, DATE_TIME_FORMATTER);
            if (createTime.isBefore(start)) {
                return false;
            }
        }

        if (endTime != null && !endTime.isEmpty()) {
            LocalDateTime end = LocalDateTime.parse(endTime, DATE_TIME_FORMATTER);
            if (createTime.isAfter(end)) {
                return false;
            }
        }

        return true;
    }

    private boolean filterByType(Transaction t, String type) {
        if (type == null || type.isEmpty()) {
            return true;
        }
        return t.getType().name().equalsIgnoreCase(type);
    }

    private boolean filterByCategory(Transaction t, String category) {
        if (category == null || category.isEmpty()) {
            return true;
        }
        return t.getCategory().equals(category);
    }

    public List<String> getCategoriesByType(String type) {
        if (type == null || type.isEmpty()) {
            return Arrays.stream(Category.values())
                    .map(Category::getName)
                    .collect(Collectors.toList());
        }

        TransactionType transactionType = TransactionType.valueOf(type.toUpperCase());
        return Category.getCategoriesByType(transactionType);
    }
}
