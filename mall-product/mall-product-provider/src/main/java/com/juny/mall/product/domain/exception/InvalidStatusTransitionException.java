package com.juny.mall.product.domain.exception;


import com.juny.mall.product.domain.model.enums.ProductStatus;

import java.io.Serial;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public class InvalidStatusTransitionException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public InvalidStatusTransitionException(ProductStatus from, ProductStatus to) {
        super("非法的状态流转：" + from + " ->" + to);
    }

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
