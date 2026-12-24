package com.juny.mall.order.provider.infrastructure.mq.message;


import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/24
 */
public record OrderStatusChangedMessage(
        Long orderId,
        String orderNo,
        Long userId,
        String fromStatus,
        String toStatus,
        String paymentNo,
        LocalDateTime changedAt,
        String traceId
) {}
