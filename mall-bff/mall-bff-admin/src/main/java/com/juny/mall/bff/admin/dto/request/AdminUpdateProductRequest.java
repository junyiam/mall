package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
public record AdminUpdateProductRequest(
        @NotNull(message = "商品ID不能为空")
        @Positive
        Long productId,

        @Size(max = 128)
        String productName,

        @Positive
        Long categoryId,
        @Positive
        Long brandId,

        @Size(max = 200)
        @Valid
        List<AdminSkuRequest> skus,

        @Size(max = 512, message = "商品主图URL不能超过512字符")
        String mainImage
) {}
