package com.juny.mall.order.provider.domain.model.valueobject;


/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record OrderNo(String value) {
    public OrderNo {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("orderNo must not be blank");
        }
    }
}
