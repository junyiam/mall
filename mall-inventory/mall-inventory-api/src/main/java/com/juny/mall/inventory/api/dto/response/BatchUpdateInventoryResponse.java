package com.juny.mall.inventory.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/20
 */
public record BatchUpdateInventoryResponse(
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
