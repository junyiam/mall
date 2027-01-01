package com.juny.mall.product.domain.exception;


import java.io.Serial;

/**
 * 商品域领域异常。单一异常类型，具体语义通过 {@link ProductDomainError}
 * detail 只进日志，不返回前端。
 * <p>
 * Created by jun.Y on 2026/12/10
 */
public class ProductDomainException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final ProductDomainError error;

    public ProductDomainException(ProductDomainError error) {
        super(error.name());
        this.error = error;
    }

    public ProductDomainException(ProductDomainError error, String detail) {
        super(detail);
        this.error = error;
    }

    public static ProductDomainException of(ProductDomainError error, String format, Object... args) {
        return new ProductDomainException(error, String.format(format, args));
    }

    public ProductDomainError getError() {
        return error;
    }
}
