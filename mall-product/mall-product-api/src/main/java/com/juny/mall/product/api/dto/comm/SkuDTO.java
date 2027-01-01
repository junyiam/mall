package com.juny.mall.product.api.dto.comm;

import jakarta.validation.constraints.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Sku 请求侧对象
 * Created by jun.Y on 2026/12/10
 */
public record SkuDTO(
        // 更新时回传已有 SKU ID；为空表示新增 SKU，创建商品时忽略客户端传入值
        @Positive(message = "SKU ID必须为正数")
        Long skuId,

        @NotBlank(message = "SKU名称不能为空")
        @Size(max = 128, message = "SKU名称不能超过128字符")
        String skuName,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.01", message = "价格必须大于0")
        @Digits(integer = 16, fraction = 2, message = "价格格式不合法")
        BigDecimal price,

        @DecimalMin(value = "0.01", message = "划线价必须大于0")
        @Digits(integer = 16, fraction = 2, message = "划线价格式不合法")
        BigDecimal marketPrice,

        @Size(max = 512, message = "SKU图片URL不能超过512字符")
        String skuImage,

        // 初始库存。创建商品或新增 SKU 时生效，更新已有 SKU 时忽略
        @Min(value = 0, message = "初始库存不能为负数")
        Integer stock,

        @Size(max = 20, message = "规格属性不能超过20项")
        Map<String, String> attributes,

        @Size(max = 50, message = "规格组合不能超过50项")
        Map<Long, String> specValues
) implements Serializable {}