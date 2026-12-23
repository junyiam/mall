package com.juny.mall.product.domain.exception;


import java.io.Serial;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public class PriceMismatchException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public PriceMismatchException(String message) {
        super(message);
    }
}
