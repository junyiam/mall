package com.juny.mall.product.infrastructure.mq.listener;


import com.juny.mall.product.infrastructure.mq.message.ProductEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * 搜索同步消费者
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "product-published-topic",
        consumerGroup = "product-search-sync-group",
        selectorExpression = "PUBLISHED")
public class ProductPublishConsumer implements RocketMQListener<ProductEventMessage> {
    @Override
    public void onMessage(ProductEventMessage message) {
        MDC.put("traceId", message.traceId());
        try {

        } finally {
            MDC.clear();
        }
    }
}
