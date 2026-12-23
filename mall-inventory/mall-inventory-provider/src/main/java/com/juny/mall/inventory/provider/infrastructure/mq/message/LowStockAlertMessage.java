package com.juny.mall.inventory.provider.infrastructure.mq.message;


import java.time.LocalDateTime;

/**
 * 低库存告警消息。
 * {@code threshold} 为该 SKU 生效的预警阈值（SKU 级或全局默认）。
 * Created by jun.Y on 2026/12/19
 */
public record LowStockAlertMessage(
        Long skuId,
        Long warehouseId,
        int availableStock,
        int threshold,
        LocalDateTime detectedAt
) {}
