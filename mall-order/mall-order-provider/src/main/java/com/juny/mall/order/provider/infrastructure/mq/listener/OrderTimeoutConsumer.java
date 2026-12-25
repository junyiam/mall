package com.juny.mall.order.provider.infrastructure.mq.listener;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.order.provider.application.service.OrderCancelAppService;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 订单超时取消消费者。
 * 延迟消息到期后检查订单状态：仍为 PENDING_PAYMENT 则自动取消。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "order-timeout-topic",
        consumerGroup = "order-timeout-cancel-group")
public class OrderTimeoutConsumer implements RocketMQListener<Long> {

    private final OrderRepository orderRepository;
    private final OrderCancelAppService cancelService;

    @Override
    public void onMessage(Long orderId) {
        try {
            var orderOpt = orderRepository.findById(orderId);
            if (orderOpt.isEmpty()) {
                log.warn("timeout order not found, orderId={}", orderId);
                return;
            }
            Order order = orderOpt.get();
            if (OrderStatus.PENDING_PAYMENT != order.getStatus()) {
                // 已支付或已取消， 无需处理
                return;
            }
            cancelService.cancel(order.getUserId(), orderId, "TIMEOUT");
            log.info("order auto cancelled on timeout, orderId={}", orderId);
        } catch (BizException e) {
            // 订单不存在 / 已支付 / 已取消等业务冲突：重试不会改变结果，
            // 记录后正常确认消息，避免 RocketMQ 无限重试最终进入死信队列。
            log.warn("timeout cancel skipped, orderId={}, code={}, reason={}",
                    orderId, e.getErrorCode().getCode(), e.getMessage());
        } catch (Exception e) {
            // 系统/下游异常（如库存服务不可用）：抛出由 MQ 重试，依靠库存幂等键保证安全。
            log.error("timeout cancel failed, orderId={}", orderId, e);
            throw e;
        }
    }
}
