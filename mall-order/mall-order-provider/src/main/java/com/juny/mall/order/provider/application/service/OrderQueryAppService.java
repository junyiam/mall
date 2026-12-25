package com.juny.mall.order.provider.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.provider.application.assembler.OrderAssembler;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
@Service
@RequiredArgsConstructor
public class OrderQueryAppService {

    private final OrderRepository orderRepository;

    public OrderDetailResponse getOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BizException(OrderErrorCode.ORDER_NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BizException(OrderErrorCode.ORDER_NOT_FOUND);
        }
        return OrderAssembler.INSTANCE.toDetailResponse(order);
    }
}
