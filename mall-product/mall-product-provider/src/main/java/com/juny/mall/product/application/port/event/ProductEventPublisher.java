package com.juny.mall.product.application.port.event;


/**
 * 商品领域事件发布端口
 * 应用层通过此接口发布事件，不感知底层是 RocketMQ 还是其他消息中间件。
 * 实现方必须保证：事件在事务提交后才发送，事务回滚时事件不发出。
 * Created by jun.Y on 2026/12/10
 */
public interface ProductEventPublisher {
    void publishProductCreated(Long productId);

    void publishProductUpdated(Long productId);

    void publishProductDeleted(Long productId);

    void publishProductPublished(Long productId);
}
