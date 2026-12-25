package com.juny.mall.order.provider.application.service;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.api.dto.response.OrderPageResponse;
import com.juny.mall.order.provider.application.assembler.OrderAssembler;
import com.juny.mall.order.provider.application.command.ListOrderCommand;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderQueryMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
@Service
@RequiredArgsConstructor
public class OrderQueryAppService {

    private final OrderRepository orderRepository;
    private final OrderQueryMapper orderQueryMapper;

    public OrderDetailResponse getOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BizException(OrderErrorCode.ORDER_NOT_FOUND));
        if (!order.getUserId().equals(userId)) {
            throw new BizException(OrderErrorCode.ORDER_NOT_FOUND);
        }
        return OrderAssembler.INSTANCE.toDetailResponse(order);
    }

    /**
     * 分页查询用户订单。
     * 列表页返回的 OrderDetailResponse 不含明细（lines 为空列表）——
     * 分页列表不需要 SKU 明细，避免 N+1 查询。
     */
    public OrderPageResponse listOrders(ListOrderCommand cmd) {
        Page<OrderPO> page = new Page<>(cmd.pageNum(), cmd.pageSize());
        IPage<OrderPO> result = orderQueryMapper.selectPage(
                page, cmd.userId(), cmd.status());

        List<OrderDetailResponse> records = result.getRecords().stream()
                .map(this::toListDetail)
                .toList();

        return new OrderPageResponse(
                records, result.getTotal(), cmd.pageNum(), cmd.pageSize());
    }

    /**
     * 列表项：只映射列表字段，不查明细
     */
    private OrderDetailResponse toListDetail(OrderPO po) {
        return new OrderDetailResponse(
                po.getId(), po.getOrderNo(), po.getUserId(), po.getStatus(),
                po.getTotalAmount(), po.getDiscountAmount(), po.getFreightAmount(),
                po.getPayAmount(),
                null, null, null, null, null, null,   // receiver_* 列表不查
                null,
                po.getPayDeadline() == null ? null : po.getPayDeadline().toString(),
                po.getPaidAt() == null ? null : po.getPaidAt().toString(),
                List.of());                           // lines 列表不返回
    }
}
