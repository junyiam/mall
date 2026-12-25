package com.juny.mall.order.provider.application.port;

import com.juny.mall.order.provider.domain.model.aggregate.Order;

/**
 * 订单事件发布端口。应用层只依赖此接口，不直接依赖 RocketMQ 实现。
 * 所有事件均在本地事务提交后（afterCommit）发出，事务回滚不发事件。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
public interface OrderEventPublisher {

    /**
     * 订单创建：发送创建事件并投递 30 分钟超时检查延迟消息。
     */
    void publishOrderCreated(Order order);

    /**
     * 订单支付确认。
     */
    void publishOrderPaid(Order order);

    /**
     * 订单取消（用户主动 / 超时自动）。
     */
    void publishOrderCancelled(Order order);
}
