package com.juny.mall.order.provider.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.provider.application.assembler.OrderAssembler;
import com.juny.mall.order.provider.application.port.InventoryPort;
import com.juny.mall.order.provider.application.port.OrderEventPublisher;
import com.juny.mall.order.provider.domain.exception.OrderDomainException;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.order.provider.infrastructure.persistence.repository.OrderFlowRecorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * 订单取消用例（用户主动取消 / 超时自动取消）。
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCancelAppService {

    private final OrderRepository orderRepository;
    private final InventoryPort inventoryPort;
    private final OrderFlowRecorder flowRecorder;
    private final OrderEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional(rollbackFor = Exception.class)
    public OrderDetailResponse cancel(Long userId, Long orderId, String reason) {
        // 校验订单是否存在
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BizException(OrderErrorCode.ORDER_NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BizException(OrderErrorCode.ORDER_NOT_FOUND);
        }

        // 已取消幂等,直接返回
        if (OrderStatus.CANCELLED == order.getStatus()) {
            return OrderAssembler.INSTANCE.toDetailResponse(order);
        }

        // 状态机：仅 PENDING_PAYMENT 可取消。
        // 并发支付等场景下状态可能已流转，领域异常统一翻译为业务错误码，不向上暴露领域异常。
        try {
            order.cancel(reason, LocalDateTime.now(clock));
        } catch (OrderDomainException e) {
            throw new BizException(OrderErrorCode.ORDER_STATUS_INVALID);
        }
        orderRepository.update(order);

        // 释放锁定库存
        for (OrderItem item : order.getItems()) {
            inventoryPort.releaseStock(item.getSkuId(), item.getQuantity(), orderId);
        }

        // 写操作流水 PENDING_PAYMENT → CANCELLED
        flowRecorder.record(
                orderId,
                order.getOrderNo().value(),
                "CANCEL",
                "PENDING_PAYMENT",
                "CANCELLED",
                null,
                userId,
                reason);

        // 发布订单取消事件
        eventPublisher.publishOrderCancelled(order);

        log.info("order cancelled, orderId={}, reason={}", orderId, reason);
        return OrderAssembler.INSTANCE.toDetailResponse(order);
    }
}
