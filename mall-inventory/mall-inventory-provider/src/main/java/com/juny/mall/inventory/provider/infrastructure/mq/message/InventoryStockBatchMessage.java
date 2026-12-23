package com.juny.mall.inventory.provider.infrastructure.mq.message;


import java.time.LocalDateTime;
import java.util.List;

/**
 * 批量库存快照消息（对账任务使用）。
 * 每条携带该 SKU 当前的最新 {@code inventoryVersion}，消费端逐条做版本检查。
 * Created by jun.Y on 2026/12/21
 */
public record InventoryStockBatchMessage(
        List<InventoryStockItem> items,
        LocalDateTime generatedAt
) {
    public InventoryStockBatchMessage {
        if (items == null) {
            items = List.of();
        }
    }

    public record InventoryStockItem(
            Long skuId,
            int availableStock,
            int inventoryVersion
    ) {}
}