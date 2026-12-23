package com.juny.mall.product.domain.model.valueobject;


/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record ProductId(Long value) {
    public ProductId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("productId must be positive");
        }
    }
}
