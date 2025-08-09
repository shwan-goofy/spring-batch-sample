package com.task.batchsample.job.aggregation;

import org.springframework.batch.item.ItemProcessor;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * 판매 데이터 집계를 처리하는 ItemProcessor다.
 * 일별, 카테고리별 집계를 수행한다.
 */
public class SalesAggregator implements ItemProcessor<SalesTransaction, SalesAggregation> {
    
    private final Map<String, SalesAggregation> dailyAggregations = new HashMap<>();
    private final Map<String, SalesAggregation> categoryAggregations = new HashMap<>();
    
    /**
     * 판매 거래를 집계한다.
     * 일별 및 카테고리별 집계를 동시에 수행한다.
     */
    @Override
    public SalesAggregation process(SalesTransaction transaction) throws Exception {
        // 거래 유효성을 검증한다
        if (!transaction.isValid()) {
            return null; // 유효하지 않은 거래는 스킵
        }
        
        // 총 금액을 계산한다
        transaction.calculateTotalAmount();
        
        // 일별 집계 키를 생성한다
        String dailyKey = transaction.getTransactionDate().toString();
        
        // 일별 집계를 수행한다
        SalesAggregation dailyAgg = dailyAggregations.computeIfAbsent(dailyKey, 
            k -> new SalesAggregation(transaction.getTransactionDate(), "DAILY"));
        dailyAgg.addTransaction(transaction);
        
        // 카테고리별 집계를 수행한다
        if (transaction.getCategory() != null) {
            SalesAggregation categoryAgg = categoryAggregations.computeIfAbsent(
                transaction.getCategory(),
                k -> new SalesAggregation(transaction.getTransactionDate(), transaction.getCategory())
            );
            categoryAgg.addTransaction(transaction);
        }
        
        // 현재 거래에 대한 단일 집계를 반환한다
        SalesAggregation result = new SalesAggregation(
            transaction.getTransactionDate(),
            transaction.getCategory()
        );
        result.addTransaction(transaction);
        
        return result;
    }
    
    /**
     * 일별 집계 결과를 반환한다.
     */
    public Map<String, SalesAggregation> getDailyAggregations() {
        return new HashMap<>(dailyAggregations);
    }
    
    /**
     * 카테고리별 집계 결과를 반환한다.
     */
    public Map<String, SalesAggregation> getCategoryAggregations() {
        return new HashMap<>(categoryAggregations);
    }
    
    /**
     * 집계 데이터를 초기화한다.
     */
    public void reset() {
        dailyAggregations.clear();
        categoryAggregations.clear();
    }
}

/**
 * 판매 집계 결과를 담는 클래스다.
 */
class SalesAggregation {
    
    private LocalDate date;
    private String aggregationType;
    private String category;
    private Integer transactionCount = 0;
    private Double totalAmount = 0.0;
    private Double averageAmount = 0.0;
    private Double minAmount = Double.MAX_VALUE;
    private Double maxAmount = 0.0;
    
    /**
     * 집계 객체를 생성한다.
     */
    public SalesAggregation(LocalDate date, String aggregationType) {
        this.date = date;
        this.aggregationType = aggregationType;
    }
    
    /**
     * 거래를 집계에 추가한다.
     */
    public void addTransaction(SalesTransaction transaction) {
        transactionCount++;
        totalAmount += transaction.getTotalAmount();
        
        if (transaction.getTotalAmount() < minAmount) {
            minAmount = transaction.getTotalAmount();
        }
        
        if (transaction.getTotalAmount() > maxAmount) {
            maxAmount = transaction.getTotalAmount();
        }
        
        averageAmount = totalAmount / transactionCount;
        
        if (transaction.getCategory() != null && category == null) {
            category = transaction.getCategory();
        }
    }
    
    // Getters and Setters
    public LocalDate getDate() {
        return date;
    }
    
    public void setDate(LocalDate date) {
        this.date = date;
    }
    
    public String getAggregationType() {
        return aggregationType;
    }
    
    public void setAggregationType(String aggregationType) {
        this.aggregationType = aggregationType;
    }
    
    public String getCategory() {
        return category;
    }
    
    public void setCategory(String category) {
        this.category = category;
    }
    
    public Integer getTransactionCount() {
        return transactionCount;
    }
    
    public void setTransactionCount(Integer transactionCount) {
        this.transactionCount = transactionCount;
    }
    
    public Double getTotalAmount() {
        return totalAmount;
    }
    
    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }
    
    public Double getAverageAmount() {
        return averageAmount;
    }
    
    public void setAverageAmount(Double averageAmount) {
        this.averageAmount = averageAmount;
    }
    
    public Double getMinAmount() {
        return minAmount == Double.MAX_VALUE ? 0.0 : minAmount;
    }
    
    public void setMinAmount(Double minAmount) {
        this.minAmount = minAmount;
    }
    
    public Double getMaxAmount() {
        return maxAmount;
    }
    
    public void setMaxAmount(Double maxAmount) {
        this.maxAmount = maxAmount;
    }
    
    @Override
    public String toString() {
        return String.format("SalesAggregation[date=%s, type=%s, category=%s, count=%d, total=%.2f, avg=%.2f]",
            date, aggregationType, category, transactionCount, totalAmount, averageAmount);
    }
}