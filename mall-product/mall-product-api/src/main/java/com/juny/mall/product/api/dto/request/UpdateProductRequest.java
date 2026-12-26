package com.juny.mall.product.api.dto.request;


import com.juny.mall.product.api.dto.comm.SkuDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record UpdateProductRequest(
        @NotNull(message = "商品ID不能为空")
        @Positive(message = "商品ID必须为正数")
        Long productId,

        @Size(max = 128, message = "商品名称不能超过128字符")
        String productName,

        @Positive(message = "类目ID必须为正数")
        Long categoryId,

        @Positive(message = "品牌ID必须为正数")
        Long brandId,

        @Size(max = 200, message = "单次最多更新200个SKU")
        @Valid
        List<SkuDTO> skus,

        @Size(max = 512, message = "商品主图URL不能超过512字符")
        String mainImage
) implements Serializable {
}