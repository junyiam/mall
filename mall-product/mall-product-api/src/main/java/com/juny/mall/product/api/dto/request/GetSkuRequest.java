package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/24
 */
public record GetSkuRequest(
        @NotNull(message = "skuId不能为空")
        Long skuId
) implements Serializable {}
