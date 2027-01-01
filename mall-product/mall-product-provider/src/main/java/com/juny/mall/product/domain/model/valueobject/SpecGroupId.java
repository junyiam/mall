package com.juny.mall.product.domain.model.valueobject;

/**
 *
 * Created by jun.Y on 2026/12/31
 */
public record SpecGroupId(Long value) {
    public SpecGroupId {
        if (value == null) throw new IllegalArgumentException("SpecGroupId must not be null");
    }

    public static SpecGroupId of(Long value) {
        return new SpecGroupId(value);
    }
}
