package com.juny.mall.product.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/21
 */
public record BatchUpdatePriceResponse(
        int total,
        int successCount,
        int failCount,
        List<ItemResult> results
) implements Serializable {
    public record ItemResult(
            Long skuId,
            boolean success,
            String errorCode,
            String message
    ) implements Serializable {}
}