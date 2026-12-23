package com.juny.mall.inventory.provider.domain.model.valueobject;


/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record SkuId(Long value) {
    public SkuId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("skuId must be positive");
        }
    }
}
