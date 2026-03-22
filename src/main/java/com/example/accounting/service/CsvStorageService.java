package com.example.accounting.service;

import com.example.accounting.entity.Category;
import com.example.accounting.entity.Transaction;
import com.example.accounting.entity.TransactionType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CsvStorageService {

    @Value("${csv.file.path:data/transactions.csv}")
    private String csvFilePath;

    private static final String[] HEADERS = {"id", "userId", "amount", "type", "category", "remark", "createTime", "updateTime"};
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final AtomicLong idGenerator = new AtomicLong(0);

    @PostConstruct
    public void init() {
        try {
            Path path = Paths.get(csvFilePath);
            if (!Files.exists(path.getParent())) {
                Files.createDirectories(path.getParent());
            }
            if (!Files.exists(path)) {
                Files.createFile(path);
                writeHeaders(path);
                log.info("创建CSV文件: {}", csvFilePath);
            } else {
                loadMaxId();
                log.info("加载CSV文件: {}, 最大ID: {}", csvFilePath, idGenerator.get());
            }
        } catch (IOException e) {
            log.error("初始化CSV文件失败", e);
            throw new RuntimeException("初始化CSV文件失败", e);
        }
    }

    private void writeHeaders(Path path) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT.withHeader(HEADERS))) {
            csvPrinter.flush();
        }
    }

    private void loadMaxId() {
        List<Transaction> transactions = readAll();
        long maxId = transactions.stream()
                .mapToLong(Transaction::getId)
                .max()
                .orElse(0);
        idGenerator.set(maxId);
    }

    public Long generateId() {
        return idGenerator.incrementAndGet();
    }

    public void save(Transaction transaction) {
        lock.writeLock().lock();
        try {
            List<Transaction> transactions = readAll();
            transactions.removeIf(t -> t.getId().equals(transaction.getId()));
            transactions.add(transaction);
            writeAll(transactions);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void deleteById(Long id) {
        lock.writeLock().lock();
        try {
            List<Transaction> transactions = readAll();
            transactions.removeIf(t -> t.getId().equals(id));
            writeAll(transactions);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Optional<Transaction> findById(Long id) {
        lock.readLock().lock();
        try {
            return readAll().stream()
                    .filter(t -> t.getId().equals(id))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<Transaction> findByUserId(Long userId) {
        lock.readLock().lock();
        try {
            return readAll().stream()
                    .filter(t -> t.getUserId().equals(userId))
                    .collect(Collectors.toList());
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<Transaction> findAll() {
        lock.readLock().lock();
        try {
            return readAll();
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<Transaction> readAll() {
        List<Transaction> transactions = new ArrayList<>();
        Path path = Paths.get(csvFilePath);

        if (!Files.exists(path)) {
            return transactions;
        }

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT
                     .withFirstRecordAsHeader()
                     .withIgnoreHeaderCase()
                     .withTrim())) {

            for (CSVRecord record : csvParser) {
                Transaction transaction = parseRecord(record);
                transactions.add(transaction);
            }
        } catch (IOException e) {
            log.error("读取CSV文件失败", e);
            throw new RuntimeException("读取CSV文件失败", e);
        }

        return transactions;
    }

    private void writeAll(List<Transaction> transactions) {
        Path path = Paths.get(csvFilePath);

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT.withHeader(HEADERS))) {

            for (Transaction t : transactions) {
                csvPrinter.printRecord(
                        t.getId(),
                        t.getUserId(),
                        t.getAmount(),
                        t.getType().name(),
                        t.getCategory(),
                        t.getRemark(),
                        t.getCreateTime().format(DATE_TIME_FORMATTER),
                        t.getUpdateTime().format(DATE_TIME_FORMATTER)
                );
            }
            csvPrinter.flush();
        } catch (IOException e) {
            log.error("写入CSV文件失败", e);
            throw new RuntimeException("写入CSV文件失败", e);
        }
    }

    private Transaction parseRecord(CSVRecord record) {
        return Transaction.builder()
                .id(Long.parseLong(record.get("id")))
                .userId(Long.parseLong(record.get("userId")))
                .amount(new BigDecimal(record.get("amount")))
                .type(TransactionType.valueOf(record.get("type")))
                .category(record.get("category"))
                .remark(record.get("remark"))
                .createTime(LocalDateTime.parse(record.get("createTime"), DATE_TIME_FORMATTER))
                .updateTime(LocalDateTime.parse(record.get("updateTime"), DATE_TIME_FORMATTER))
                .build();
    }
}
