package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record AdminOffShelfProductRequest(
        @NotNull(message = "商品ID不能为空")
        @Positive(message = "商品ID必须为正数")
        Long productId
) {}
