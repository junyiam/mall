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
 * 订单支付用例（支付回调触发）。
 * 幂等：已支付订单重复确认回返成功。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderPayAppService {

    private final OrderRepository orderRepository;
    private final InventoryPort inventoryPort;
    private final OrderFlowRecorder flowRecorder;
    private final OrderEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional(rollbackFor = Exception.class)
    public OrderDetailResponse confirmPay(Long orderId, String paymentNo) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BizException(OrderErrorCode.ORDER_NOT_FOUND));

        // 已支付幂等，直接返回
        if (OrderStatus.PAID == order.getStatus() || OrderStatus.FULFILLING == order.getStatus()
                || OrderStatus.COMPLETED == order.getStatus()) {
            log.info("confirmPay idempotent hit, orderId={}", orderId);
            return OrderAssembler.INSTANCE.toDetailResponse(order);
        }

        if (OrderStatus.CANCELLED == order.getStatus()) {
            throw new BizException(OrderErrorCode.ORDER_ALREADY_CANCELLED);
        }

        // 状态机：PENDING_PAYMENT → PAID
        try {
            order.markPaid(paymentNo, LocalDateTime.now(clock));
        } catch (OrderDomainException e) {
            throw new BizException(OrderErrorCode.ORDER_STATUS_INVALID);
        }
        orderRepository.update(order);

        // 确认扣减库存（locked → sold）
        for (OrderItem item : order.getItems()) {
            inventoryPort.confirmStock(
                    item.getSkuId(), item.getQuantity(), orderId);
        }

        // 写操作流水：PENDING_PAYMENT → PAID
        flowRecorder.record(orderId, order.getOrderNo().value(),
                "PAY", "PENDING_PAYMENT", "PAID",
                null, null, null);

        // 发布订单已支付事件
        eventPublisher.publishOrderPaid(order);

        log.info("order paid, orderId={}, paymentNo={}", orderId, paymentNo);
        return OrderAssembler.INSTANCE.toDetailResponse(order);
    }
}

