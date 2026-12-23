package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record OffShelfProductRequest(
        @NotNull(message = "商品ID不能为空")
        @Positive(message = "商品ID必须为正数")
        Long productId
) implements Serializable {}
