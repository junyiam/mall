package com.juny.mall.product.infrastructure.mq.producer;


import com.juny.mall.product.application.port.event.ProductEventPublisher;
import com.juny.mall.product.infrastructure.mq.message.ProductEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventPublisherImpl implements ProductEventPublisher {

    private static final String TAG_CREATED = "CREATED";
    private static final String TAG_UPDATED = "UPDATED";
    private static final String TAG_DELETE = "DELETED";
    private static final String TAG_PUBLISHED = "PUBLISHED";

    private final RocketMQTemplate rocketMQTemplate;

    @Override
    public void publishProductCreated(Long productId) {
        publishAfterCommit("product-created-topic", TAG_CREATED, productId);
    }

    @Override
    public void publishProductUpdated(Long productId) {
        publishAfterCommit("product-updated-topic", TAG_UPDATED, productId);
    }

    @Override
    public void publishProductDeleted(Long productId) {
        publishAfterCommit("proudct-deleted-topic", TAG_DELETE, productId);
    }

    @Override
    public void publishProductPublished(Long productId) {
        publishAfterCommit("product-published-topic", TAG_PUBLISHED, productId);
    }

    /**
     * 事务提交后发送消息
     * 无事务上下文立即发送（如查询后手动触发事件的场景）。
     *
     * @param topic
     * @param tag
     * @param productId
     */
    private void publishAfterCommit(String topic, String tag, Long productId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            doSend(topic, tag, productId);
                        }
                    });
        }
    }

    private void doSend(String topic, String tag, Long productId) {
        ProductEventMessage message = ProductEventMessage.builder()
                .productId(productId)
                .eventType(tag)
                .occurredAt(LocalDateTime.now())
                .traceId(MDC.get("traceId"))
                .build();

        String destination = topic + ":" + tag;
        try {
            SendResult result = rocketMQTemplate.syncSend(destination,
                    MessageBuilder.withPayload(message)
                            .setHeader("KEYS", productId)
                            .build());
            if (result.getSendStatus() != SendStatus.SEND_OK) {
                log.error("product event send failed, topic={}, productId={}, status={}",
                        destination, productId, result.getSendStatus());
            } else {
                log.info("product event sent, topic={}, productId={}, msgId={}",
                        destination, productId, result.getMsgId());
            }
        } catch (Exception e) {
            log.error("product event send error, topic={}, productId={}",
                    destination, productId, e);
        }
    }
}
