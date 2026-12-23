package com.juny.mall.product.domain.model.valueobject;


/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record CategoryPath(String value) {
    public CategoryPath {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("categoryPath must not be blank");
        }
    }

    public static CategoryPath of(String path) {
        return new CategoryPath(path);
    }
}
