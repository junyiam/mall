package com.juny.mall.inventory.provider.infrastructure.mq.message;


import java.time.LocalDateTime;

/**
 * 库存恢复消息。
 * 库存从 {@code <= threshold} 变回 {@code > threshold} 时发出，
 * 消费端查告警状态表判断是否需要发恢复通知。
 * Created by jun.Y on 2026/12/21
 */
public record StockRecoveredMessage(
        Long skuId,
        Long warehouseId,
        int availableStock,
        LocalDateTime recoveredAt
) {}
