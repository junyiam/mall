package com.juny.mall.product.domain.model.valueobject;

/**
 *
 * Created by jun.Y on 2026/12/31
 */
public record CategoryId(Long value) {
    public CategoryId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("CategoryId must be positive");
        }
    }

    public static CategoryId of(Long value) {
        return new CategoryId(value);
    }
}
