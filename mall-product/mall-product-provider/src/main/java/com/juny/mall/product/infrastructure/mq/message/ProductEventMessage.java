package com.juny.mall.product.infrastructure.mq.message;


import lombok.Builder;

import java.time.LocalDateTime;

/**
 * 商品事件消息体。
 * 只含消费方需要的标识字段，消费方按 productId 回查最新状态。
 * 避免消息体携带可能过期的完整快照。
 * Created by jun.Y on 2026/12/11
 */
@Builder
public record ProductEventMessage(
        Long productId,
        String eventType,
        LocalDateTime occurredAt,
        String traceId
) {}
