package com.task.batchsample.job.csv;

/**
 * 상품 도메인 모델이다.
 * CSV 파일에서 읽고 쓰는 데이터 구조를 정의한다.
 */
public class Product {
    
    private Long id;
    private String name;
    private String category;
    private Double originalPrice;
    private Double discountRate;
    private Double finalPrice;
    private String status;
    
    /**
     * 기본 생성자다.
     */
    public Product() {
    }
    
    /**
     * 모든 필드를 초기화하는 생성자다.
     */
    public Product(Long id, String name, String category, Double originalPrice) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.originalPrice = originalPrice;
    }
    
    /**
     * Builder 패턴을 위한 정적 팩토리 메서드다.
     */
    public static ProductBuilder builder() {
        return new ProductBuilder();
    }
    
    /**
     * 할인가를 계산한다.
     * 원가격에 할인율을 적용하여 최종 가격을 산출한다.
     */
    public void calculateFinalPrice() {
        if (discountRate != null && originalPrice != null) {
            this.finalPrice = originalPrice * (1 - discountRate / 100);
        } else {
            this.finalPrice = originalPrice;
        }
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getCategory() {
        return category;
    }
    
    public void setCategory(String category) {
        this.category = category;
    }
    
    public Double getOriginalPrice() {
        return originalPrice;
    }
    
    public void setOriginalPrice(Double originalPrice) {
        this.originalPrice = originalPrice;
    }
    
    public Double getDiscountRate() {
        return discountRate;
    }
    
    public void setDiscountRate(Double discountRate) {
        this.discountRate = discountRate;
    }
    
    public Double getFinalPrice() {
        return finalPrice;
    }
    
    public void setFinalPrice(Double finalPrice) {
        this.finalPrice = finalPrice;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    /**
     * Product Builder 클래스다.
     * 객체 생성을 유연하게 처리한다.
     */
    public static class ProductBuilder {
        private Long id;
        private String name;
        private String category;
        private Double originalPrice;
        private Double discountRate;
        
        public ProductBuilder id(Long id) {
            this.id = id;
            return this;
        }
        
        public ProductBuilder name(String name) {
            this.name = name;
            return this;
        }
        
        public ProductBuilder category(String category) {
            this.category = category;
            return this;
        }
        
        public ProductBuilder originalPrice(Double originalPrice) {
            this.originalPrice = originalPrice;
            return this;
        }
        
        public ProductBuilder discountRate(Double discountRate) {
            this.discountRate = discountRate;
            return this;
        }
        
        public Product build() {
            Product product = new Product();
            product.id = this.id;
            product.name = this.name;
            product.category = this.category;
            product.originalPrice = this.originalPrice;
            product.discountRate = this.discountRate;
            return product;
        }
    }
    
    @Override
    public String toString() {
        return "Product{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", category='" + category + '\'' +
                ", originalPrice=" + originalPrice +
                ", discountRate=" + discountRate +
                ", finalPrice=" + finalPrice +
                ", status='" + status + '\'' +
                '}';
    }
}