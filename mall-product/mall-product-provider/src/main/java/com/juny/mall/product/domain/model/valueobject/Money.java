package com.juny.mall.product.domain.model.valueobject;


import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record Money(BigDecimal amount) {

    public static Money of(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("amount must be non-negative");
        }
        return new Money(amount.setScale(2, RoundingMode.HALF_UP));
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    public Money add(Money other) {
        return Money.of(amount.add(other.amount));
    }
}
