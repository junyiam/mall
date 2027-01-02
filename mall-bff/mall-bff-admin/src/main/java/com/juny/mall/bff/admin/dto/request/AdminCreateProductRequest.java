package com.juny.mall.bff.admin.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminCreateProductRequest(
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 128, message = "商品名称不能超过128字符")
        String productName,

        @NotNull(message = "类目ID不能为空")
        @Positive(message = "类目ID必须为正数")
        Long categoryId,

        @Positive(message = "品牌ID必须为正数")
        Long brandId,

        @NotEmpty(message = "SKU列表不能为空")
        @Size(max = 200, message = "单次最多创建200个SKU")
        @Valid
        List<AdminSkuRequest> skus,

        @Size(max = 512, message = "商品主图URL不能超过512字符")
        String mainImage
) implements Serializable {}