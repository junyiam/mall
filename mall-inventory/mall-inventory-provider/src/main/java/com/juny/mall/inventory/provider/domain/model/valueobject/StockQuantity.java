package com.juny.mall.inventory.provider.domain.model.valueobject;


/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record StockQuantity(int value) {
    public StockQuantity {
        if (value < 0) {
            throw new IllegalArgumentException("stock quantity must be non-negative");
        }
    }

    public StockQuantity add(int delta) {
        return new StockQuantity(value + delta);
    }

    public StockQuantity subtract(int delta) {
        if (value < delta) {
            throw new IllegalArgumentException(
                    "insufficient stock: current=" + value + ", needed=" + delta);
        }
        return new StockQuantity(value - delta);
    }
}
