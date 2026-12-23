package com.juny.mall.product.api.dto.response;


import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 后台 SKU 列表响应。
 * 只包含 product-service 拥有的字段——stock 和 lowStockThreshold 由 BFF 从
 * inventory-service 补充。
 * Created by jun.Y on 2026/12/21
 */
public record ListAdminSkusResponse(
        Long productId,
        String productName,
        String productStatus,
        List<AdminSkuItem> skus
) implements Serializable {
    public ListAdminSkusResponse {
        if (skus == null) skus = List.of();
    }

    public record AdminSkuItem(
            Long skuId,
            String skuCode,
            String skuName,
            Map<String, String> attributes,
            BigDecimal price,
            BigDecimal marketPrice,
            String status
    ) implements Serializable {}
}
