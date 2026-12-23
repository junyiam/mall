package com.juny.mall.order.provider.domain.repository;


import com.juny.mall.order.provider.domain.model.aggregate.Order;

import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/23
 */
public interface OrderRepository {

    void add(Order order);

    void update(Order order);

    Optional<Order> findById(Long orderId);

    Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);
}
