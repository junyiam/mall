package com.juny.mall.product.api.dto.response;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record SkuDetailResponse(
        Long skuId,
        String skuName,
        BigDecimal price,
        BigDecimal marketPrice,
        String skuImage,
        Map<String, String> attributes,
        String status
) implements Serializable {
}