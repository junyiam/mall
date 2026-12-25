package com.juny.mall.order.provider.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.api.dto.response.OrderPageResponse;
import com.juny.mall.order.provider.application.assembler.OrderAssembler;
import com.juny.mall.order.provider.application.command.ListOrderCommand;
import com.juny.mall.order.provider.application.port.OrderQueryPort;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderQueryAppService {

    private final OrderRepository orderRepository;
    private final OrderQueryPort orderQueryPort;

    public OrderDetailResponse getOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BizException(OrderErrorCode.ORDER_NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BizException(OrderErrorCode.ORDER_NOT_FOUND);
        }
        return OrderAssembler.INSTANCE.toDetailResponse(order);
    }

    /**
     * 分页查询用户订单列表。
     * <p>
     * {@code status} 非空时校验是否为合法枚举值——非法值抛
     * {@code ORDER_PARAM_INVALID}（103001），不静默返回空列表。
     */
    public OrderPageResponse listOrders(ListOrderCommand cmd) {
        if (cmd.status() != null && !cmd.status().isBlank()) {
            try {
                OrderStatus.of(cmd.status());
            } catch (IllegalArgumentException e) {
                log.warn("invalid order status filter, userId={}, status={}",
                        cmd.userId(), cmd.status());
                throw new BizException(OrderErrorCode.ORDER_PARAM_INVALID);
            }
        }

        return orderQueryPort.listOrders(
                cmd.userId(), cmd.status(), cmd.pageNum(), cmd.pageSize());
    }
}
