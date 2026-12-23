package com.juny.mall.inventory.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record InventoryFlowPageResponse(
        List<InventoryFlowItem> records,
        long total,
        int pageNum,
        int pageSize
) implements Serializable {
    public InventoryFlowPageResponse {
        if (records == null) records = List.of();
    }

    public record InventoryFlowItem(
            Long flowId,
            Long skuId,
            String operationType,
            int quantity,
            Long orderId,
            String traceId,
            String createdAt
    ) implements Serializable {}
}