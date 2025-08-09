package com.task.batchsample.job.aggregation;

import java.time.LocalDate;

/**
 * 판매 거래 도메인 모델이다.
 * 개별 판매 거래 정보를 담는다.
 */
public class SalesTransaction {
    
    private Long id;
    private String productId;
    private String customerId;
    private LocalDate transactionDate;
    private Integer quantity;
    private Double unitPrice;
    private Double totalAmount;
    private String category;
    private String region;
    private String status;
    
    /**
     * 기본 생성자다.
     */
    public SalesTransaction() {
    }
    
    /**
     * Builder 패턴을 위한 정적 팩토리 메서드다.
     */
    public static SalesTransactionBuilder builder() {
        return new SalesTransactionBuilder();
    }
    
    /**
     * 총 거래 금액을 계산한다.
     */
    public void calculateTotalAmount() {
        if (quantity != null && unitPrice != null) {
            this.totalAmount = quantity * unitPrice;
        }
    }
    
    /**
     * 거래가 유효한지 검증한다.
     */
    public boolean isValid() {
        return id != null 
            && productId != null 
            && customerId != null 
            && quantity != null && quantity > 0
            && unitPrice != null && unitPrice > 0;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getProductId() {
        return productId;
    }
    
    public void setProductId(String productId) {
        this.productId = productId;
    }
    
    public String getCustomerId() {
        return customerId;
    }
    
    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }
    
    public LocalDate getTransactionDate() {
        return transactionDate;
    }
    
    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }
    
    public Integer getQuantity() {
        return quantity;
    }
    
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
    
    public Double getUnitPrice() {
        return unitPrice;
    }
    
    public void setUnitPrice(Double unitPrice) {
        this.unitPrice = unitPrice;
    }
    
    public Double getTotalAmount() {
        return totalAmount;
    }
    
    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }
    
    public String getCategory() {
        return category;
    }
    
    public void setCategory(String category) {
        this.category = category;
    }
    
    public String getRegion() {
        return region;
    }
    
    public void setRegion(String region) {
        this.region = region;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    /**
     * SalesTransaction Builder 클래스다.
     */
    public static class SalesTransactionBuilder {
        private Long id;
        private String productId;
        private String customerId;
        private LocalDate transactionDate;
        private Integer quantity;
        private Double unitPrice;
        private String category;
        private String region;
        
        public SalesTransactionBuilder id(Long id) {
            this.id = id;
            return this;
        }
        
        public SalesTransactionBuilder productId(String productId) {
            this.productId = productId;
            return this;
        }
        
        public SalesTransactionBuilder customerId(String customerId) {
            this.customerId = customerId;
            return this;
        }
        
        public SalesTransactionBuilder transactionDate(LocalDate transactionDate) {
            this.transactionDate = transactionDate;
            return this;
        }
        
        public SalesTransactionBuilder quantity(Integer quantity) {
            this.quantity = quantity;
            return this;
        }
        
        public SalesTransactionBuilder unitPrice(Double unitPrice) {
            this.unitPrice = unitPrice;
            return this;
        }
        
        public SalesTransactionBuilder category(String category) {
            this.category = category;
            return this;
        }
        
        public SalesTransactionBuilder region(String region) {
            this.region = region;
            return this;
        }
        
        public SalesTransaction build() {
            SalesTransaction transaction = new SalesTransaction();
            transaction.id = this.id;
            transaction.productId = this.productId;
            transaction.customerId = this.customerId;
            transaction.transactionDate = this.transactionDate;
            transaction.quantity = this.quantity;
            transaction.unitPrice = this.unitPrice;
            transaction.category = this.category;
            transaction.region = this.region;
            return transaction;
        }
    }
    
    @Override
    public String toString() {
        return "SalesTransaction{" +
                "id=" + id +
                ", productId='" + productId + '\'' +
                ", customerId='" + customerId + '\'' +
                ", transactionDate=" + transactionDate +
                ", quantity=" + quantity +
                ", unitPrice=" + unitPrice +
                ", totalAmount=" + totalAmount +
                ", category='" + category + '\'' +
                ", region='" + region + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}