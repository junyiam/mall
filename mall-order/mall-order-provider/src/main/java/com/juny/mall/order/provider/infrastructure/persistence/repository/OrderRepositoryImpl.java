package com.juny.mall.order.provider.infrastructure.persistence.repository;


import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.order.provider.infrastructure.persistence.converter.OrderPOConverter;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderItemMapper;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderItemPO;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 订单仓储实现。
 * <p>
 * 不声明 @Transactional——事务由应用层声明。
 * 乐观锁：update 时 version 来自领域对象，不查库。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderPOConverter converter;
    private final Clock clock;

    @Override
    public void add(Order order) {
        LocalDateTime now = LocalDateTime.now(clock);
        OrderPO po = converter.toPO(order);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        orderMapper.insert(po);
        // 应用层在锁定库存前已预分配 orderId（作为库存操作幂等键），此处不得再次 assignId，
        // 否则领域聚合的 ID 不可变约束会抛异常导致整个创建事务回滚。
        if (order.getId() == null) {
            order.assignId(po.getId());
        }

        for (OrderItem item : order.getItems()) {
            OrderItemPO itemPO = converter.toItemPO(
                    item, po.getId(), order.getOrderNo().value(), order.getUserId());
            orderItemMapper.insert(itemPO);
        }
        log.info("order added, orderId={}, orderNo={}, itemCount={}",
                order.getId(), order.getOrderNo().value(), order.getItems().size());
    }

    @Override
    public void update(Order order) {
        LocalDateTime now = LocalDateTime.now(clock);
        OrderPO po = converter.toPO(order);
        po.setVersion(order.getVersion());
        po.setUpdatedAt(now);
        int affected = orderMapper.updateById(po);
        if (affected == 0) {
            log.warn("order update conflict, orderId={}, expectedVersion={}",
                    order.getId(), order.getVersion());
            throw new SystemException(OrderErrorCode.ORDER_DB_ERROR);
        }
        order.incrementVersion();
    }

    @Override
    public Optional<Order> findById(Long orderId) {
        OrderPO po = orderMapper.selectByIdNoDeleted(orderId);
        if (po == null) return Optional.empty();
        List<OrderItemPO> itemPOs = orderItemMapper.selectByOrderId(orderId);
        return Optional.of(converter.toDomain(po, itemPOs));
    }

    @Override
    public Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey) {
        OrderPO po = orderMapper.selectByIdempotencyKey(userId, idempotencyKey);
        if (po == null) return Optional.empty();

        // 幂等命中返回完整订单：需要按 orderId 查明细
        return findById(po.getId());
    }
}
