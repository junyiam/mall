package com.juny.mall.order.provider.infrastructure.persistence.repository;

import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.model.valueobject.Money;
import com.juny.mall.order.provider.domain.model.valueobject.OrderNo;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;
import com.juny.mall.order.provider.infrastructure.persistence.converter.OrderPOConverter;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderItemMapper;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderItemPO;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link OrderRepositoryImpl} 单元测试。
 * <p>
 * 重点回归：应用层在锁库存前已预分配 orderId，{@code add} 不得再次调用
 * {@code order.assignId(...)}，否则触发聚合 ID 不可变约束，导致创建订单必失败回滚。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@ExtendWith(MockitoExtension.class)
class OrderRepositoryImplTest {

    private static final Long USER_ID = 1L;
    private static final Long ORDER_ID = 100L;
    private static final Long SKU_ID = 2001L;
    private static final String ORDER_NO = "2026122512000000010001";

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneId.of("Asia/Shanghai"));

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private OrderPOConverter converter;

    private OrderRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new OrderRepositoryImpl(orderMapper, orderItemMapper, converter, CLOCK);
    }

    @Test
    void add_withPreassignedId_insertsWithoutReassigning() {
        Order order = pendingOrder();
        OrderPO orderPO = new OrderPO();
        orderPO.setId(ORDER_ID);

        when(converter.toPO(order)).thenReturn(orderPO);
        when(orderMapper.insert(any(OrderPO.class))).thenReturn(1);
        when(converter.toItemPO(any(OrderItem.class), eq(ORDER_ID), eq(ORDER_NO), eq(USER_ID)))
                .thenReturn(new OrderItemPO());
        when(orderItemMapper.insert(any(OrderItemPO.class))).thenReturn(1);

        // 修复前这里会因重复 assignId 抛 OrderDomainException
        assertThatCode(() -> repository.add(order)).doesNotThrowAnyException();

        assertThat(order.getId()).isEqualTo(ORDER_ID);
        verify(orderMapper).insert(orderPO);
        verify(orderItemMapper).insert(any(OrderItemPO.class));
    }

    @Test
    void update_whenOptimisticLockConflict_throwsSystemExceptionAndKeepsVersion() {
        Order order = pendingOrder();
        when(converter.toPO(order)).thenReturn(new OrderPO());
        when(orderMapper.updateById(any(OrderPO.class))).thenReturn(0);

        assertThatThrownBy(() -> repository.update(order))
                .isInstanceOf(SystemException.class);
        assertThat(order.getVersion()).isZero();
    }

    private Order pendingOrder() {
        ReceiverInfo receiver = new ReceiverInfo(
                "张三", "13800000000", "浙江省", "杭州市", "西湖区", "文三路 1 号");
        OrderItem item = OrderItem.create(
                3001L, SKU_ID, "测试 SKU", null, java.util.Map.of(),
                Money.of(new BigDecimal("99.00")), 1);
        LocalDateTime deadline = LocalDateTime.now(CLOCK).plusMinutes(30);
        Order order = Order.create(
                USER_ID, "idem-key-1", new OrderNo(ORDER_NO),
                List.of(item), Money.zero(), Money.zero(), receiver,
                null, deadline);
        order.assignId(ORDER_ID);
        return order;
    }
}
