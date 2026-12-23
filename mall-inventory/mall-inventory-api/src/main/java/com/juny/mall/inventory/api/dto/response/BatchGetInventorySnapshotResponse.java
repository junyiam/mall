package com.juny.mall.inventory.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/20
 */
public record BatchGetInventorySnapshotResponse(
        List<InventorySnapshotItem> items
) implements Serializable {
    public BatchGetInventorySnapshotResponse {
        if (items == null) items = List.of();
    }

    public record InventorySnapshotItem(
            Long skuId,
            Long warehouseId,
            int availableStock,
            int lockedStock,
            int soldStock,
            Integer lowStockThreshold
    ) implements Serializable {}
}