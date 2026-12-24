package com.juny.mall.order.provider.infrastructure.mq.message;


import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/24
 */
public record OrderCreatedMessage(
        Long orderId,
        String orderNo,
        Long userId,
        BigDecimal payAmount,
        LocalDateTime payDeadLine,
        LocalDateTime createAt,
        String traceId
) {}
