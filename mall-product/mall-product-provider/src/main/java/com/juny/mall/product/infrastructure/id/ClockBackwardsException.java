package com.juny.mall.product.infrastructure.id;

import java.io.Serial;

public class ClockBackwardsException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ClockBackwardsException(String message) {
        super(message);
    }
}