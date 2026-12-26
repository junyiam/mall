package com.juny.mall.product.api.dto.request;

import com.juny.mall.product.api.dto.comm.SkuDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record CreateProductRequest(
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 128)
        String productName,

        @NotNull(message = "类目ID不能为空")
        @Positive
        Long categoryId,

        @Positive(message = "品牌ID必须为正数")
        Long brandId,

        @NotEmpty(message = "SKU列表不能为空")
        @Size(max = 200)
        @Valid
        List<SkuDTO> skus,

        @Size(max = 512, message = "商品主图URL不能超过512字符")
        String mainImage
) implements Serializable {
}