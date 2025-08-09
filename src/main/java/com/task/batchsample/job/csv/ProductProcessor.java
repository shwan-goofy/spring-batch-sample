package com.task.batchsample.job.csv;

import org.springframework.batch.item.ItemProcessor;

/**
 * 상품 데이터를 처리하는 ItemProcessor다.
 * 카테고리별 할인율을 적용하고 최종 가격을 계산한다.
 */
public class ProductProcessor implements ItemProcessor<Product, Product> {
    
    /**
     * 상품 데이터를 처리한다.
     * 카테고리에 따른 할인율을 적용하고 최종 가격을 계산한다.
     * 
     * @param product 입력 상품 데이터
     * @return 처리된 상품 데이터
     */
    @Override
    public Product process(Product product) throws Exception {
        // 카테고리별 할인율을 적용한다
        applyDiscountByCategory(product);
        
        // 최종 가격을 계산한다
        product.calculateFinalPrice();
        
        // 처리 상태를 설정한다
        product.setStatus("PROCESSED");
        
        // 비즈니스 규칙: 가격이 0 이하인 상품은 필터링한다
        if (product.getFinalPrice() != null && product.getFinalPrice() <= 0) {
            return null; // null 반환 시 해당 아이템은 Writer로 전달되지 않는다
        }
        
        return product;
    }
    
    /**
     * 카테고리별 할인율을 적용한다.
     * 전자제품: 10%, 의류: 20%, 식품: 5%, 기타: 0%
     */
    private void applyDiscountByCategory(Product product) {
        if (product.getCategory() == null) {
            product.setDiscountRate(0.0);
            return;
        }
        
        switch (product.getCategory().toUpperCase()) {
            case "ELECTRONICS":
                product.setDiscountRate(10.0);
                break;
            case "CLOTHING":
                product.setDiscountRate(20.0);
                break;
            case "FOOD":
                product.setDiscountRate(5.0);
                break;
            case "BOOKS":
                product.setDiscountRate(15.0);
                break;
            default:
                product.setDiscountRate(0.0);
                break;
        }
    }
}