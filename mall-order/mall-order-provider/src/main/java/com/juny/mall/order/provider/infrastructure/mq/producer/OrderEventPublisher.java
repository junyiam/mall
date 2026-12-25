package com.juny.mall.order.provider.infrastructure.mq.producer;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.infrastructure.mq.message.OrderCreatedMessage;
import com.juny.mall.order.provider.infrastructure.mq.message.OrderStatusChangedMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;

/**
 * 订单事件发布器。
 * <ul>
 *     <li>@{code order-created-topic}：订单创建事件z,通知履约/积分旁路</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/24
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private static final String TOPIC_CREATED = "order-created-topic";
    private static final String TOPIC_PAID = "order-paid-topic";
    private static final String TOPIC_CANCELLED = "order-cancelled-topic";
    private static final String TOPIC_TIMEOUT = "order-timeout-topic";

    private final RocketMQTemplate rocketMQTemplate;

    public void publishOrderCreated(Order order) {
        runAfterCommit(() -> {
            OrderCreatedMessage msg = new OrderCreatedMessage(
                    order.getId(), order.getOrderNo().value(), order.getUserId(),
                    order.getPayAmount().amount(), order.getPayDeadline(),
                    order.getCreatedAt(), MDC.get(AuthConstants.MDC_TRACE_ID));
            rocketMQTemplate.syncSend(TOPIC_CREATED, msg);
            // 延迟：30 分钟后检查
            rocketMQTemplate.syncSend(TOPIC_TIMEOUT,
                    MessageBuilder.withPayload(order.getId()).build(),
                    (int) Duration.ofMinutes(30).toMillis());
            log.info("order created event sent, orderId={}", order.getId());
        });
    }

    public void publishOrderPaid(Order order) {
        runAfterCommit(() -> {
            OrderStatusChangedMessage msg = new OrderStatusChangedMessage(
                    order.getId(), order.getOrderNo().value(), order.getUserId(),
                    "PENDING_PAYMENT", "PAID", null,
                    order.getPaidAt(), MDC.get(AuthConstants.MDC_TRACE_ID));
            rocketMQTemplate.syncSend(TOPIC_PAID, msg);
            log.info("order paid event sent, orderId={}", order.getId());
        });
    }

    public void publishOrderCancelled(Order order) {
        runAfterCommit(() -> {
            OrderStatusChangedMessage msg = new OrderStatusChangedMessage(
                    order.getId(), order.getOrderNo().value(), order.getUserId(),
                    "PENDING_PAYMENT", "CANCELLED", null,
                    order.getCancelledAt(), MDC.get(AuthConstants.MDC_TRACE_ID));
            rocketMQTemplate.syncSend(TOPIC_CANCELLED, msg);
        });
        log.info("order cancelled event sent, orderId={}", order.getId());
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
