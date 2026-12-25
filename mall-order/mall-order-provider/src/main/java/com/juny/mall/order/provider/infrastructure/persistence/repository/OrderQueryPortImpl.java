package com.juny.mall.order.provider.infrastructure.persistence.repository;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.api.dto.response.OrderPageResponse;
import com.juny.mall.order.provider.application.port.OrderQueryPort;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderQueryMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 订单读模型端口实现。
 * <p>
 * 调用 {@code OrderQueryMapper} 执行分页 SQL，将 {@code IPage<OrderPO>}
 * 翻译为 {@code OrderPageResponse}——{@code IPage} 和 {@code OrderPO}
 * 是 infrastructure 类型， 不出本类。
 * <p>
 * <b>列表项组装</b>：{@code OrderDetailResponse} 复用于列表项，
 * {@code receiver*=null}、{@code lines=空列表}——与 SQL 的 SELECT 列一致，避免 N+1 查询。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OrderQueryPortImpl implements OrderQueryPort {

    private final OrderQueryMapper queryMapper;

    @Override
    public OrderPageResponse listOrders(Long userId, String status, int pageNum, int pageSize) {
        Page<OrderPO> page = new Page<>(pageNum, pageSize);
        IPage<OrderPO> result = queryMapper.selectPage(page, userId, status);

        List<OrderDetailResponse> records = result.getRecords().stream()
                .map(this::toListDetail)
                .toList();

        log.debug("order list queried, userId={}, status={}, pageNum={}, pageSize={}, total={}",
                userId, status, pageNum, pageSize, result.getTotal());

        return new OrderPageResponse(
                records, result.getTotal(), pageNum, pageSize);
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
