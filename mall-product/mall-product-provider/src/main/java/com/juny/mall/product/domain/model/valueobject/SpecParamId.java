package com.juny.mall.product.domain.model.valueobject;

/**
 *
 * Created by jun.Y on 2026/12/31
 */
public record SpecParamId(Long value) {
    public SpecParamId {
        if (value == null) throw new IllegalArgumentException("SpecParamId must not be null");
    }

    public static SpecParamId of(Long value) {
        return new SpecParamId(value);
    }
}
