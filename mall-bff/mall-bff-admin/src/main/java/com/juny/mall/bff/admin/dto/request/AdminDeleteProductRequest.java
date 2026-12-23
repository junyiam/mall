package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
public record AdminDeleteProductRequest(
        @NotNull @Positive Long productId
) {}
