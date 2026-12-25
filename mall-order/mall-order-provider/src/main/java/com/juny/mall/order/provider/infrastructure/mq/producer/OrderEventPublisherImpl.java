package com.juny.mall.order.provider.infrastructure.mq.producer;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.order.provider.application.port.OrderEventPublisher;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.infrastructure.mq.message.OrderCreatedMessage;
import com.juny.mall.order.provider.infrastructure.mq.message.OrderStatusChangedMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;

/**
 * 订单事件发布器。
 * <ul>
 *     <li>@{code order-created-topic}：订单创建事件,通知履约/积分旁路</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/24
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisherImpl implements OrderEventPublisher {

    private static final String TOPIC_CREATED = "order-created-topic";
    private static final String TOPIC_PAID = "order-paid-topic";
    private static final String TOPIC_CANCELLED = "order-cancelled-topic";
    private static final String TOPIC_TIMEOUT = "order-timeout-topic";

    private final RocketMQTemplate rocketMQTemplate;

    /**
     * 支付超时分钟数，需与订单 payDeadline、broker 定时消息保持一致。
     */
    @Value("${mall.order.pay-timeout-minutes:30}")
    private long payTimeoutMinutes;

    @Override
    public void publishOrderCreated(Order order) {
        runAfterCommit(() -> {
            OrderCreatedMessage msg = new OrderCreatedMessage(
                    order.getId(), order.getOrderNo().value(), order.getUserId(),
                    order.getPayAmount().amount(), order.getPayDeadline(),
                    order.getCreatedAt(), MDC.get(AuthConstants.MDC_TRACE_ID));
            rocketMQTemplate.syncSend(TOPIC_CREATED, msg);
            // 定时消息：到期后再检查订单是否仍待支付。
            // 注意不能调用三参 syncSend(topic, msg, timeout)——第三个参数是「发送超时(ms)」
            // 而非延迟时间，那样消息会立即投递，导致刚创建的订单被立刻超时取消。
            rocketMQTemplate.syncSendDelayTimeMills(TOPIC_TIMEOUT,
                    MessageBuilder.withPayload(order.getId()).build(),
                    Duration.ofMinutes(payTimeoutMinutes).toMillis());
            log.info("order created event sent, orderId={}, timeoutMinutes={}",
                    order.getId(), payTimeoutMinutes);
        });
    }

    @Override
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

    @Override
    public void publishOrderCancelled(Order order) {
        runAfterCommit(() -> {
            OrderStatusChangedMessage msg = new OrderStatusChangedMessage(
                    order.getId(), order.getOrderNo().value(), order.getUserId(),
                    "PENDING_PAYMENT", "CANCELLED", null,
                    order.getCancelledAt(), MDC.get(AuthConstants.MDC_TRACE_ID));
            rocketMQTemplate.syncSend(TOPIC_CANCELLED, msg);
            log.info("order cancelled event sent, orderId={}", order.getId());
        });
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
