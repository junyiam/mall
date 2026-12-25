package com.juny.mall.order.provider.application.service;

import com.juny.mall.comm.exception.BizException;
import com.juny.mall.order.provider.application.port.InventoryPort;
import com.juny.mall.order.provider.application.port.OrderEventPort;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.domain.model.valueobject.Money;
import com.juny.mall.order.provider.domain.model.valueobject.OrderNo;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link OrderCancelAppService} 单元测试。
 * <p>
 * 重点回归：clock 必须通过构造器注入（历史上漏写 final 导致取消必 NPE），
 * 以及并发支付后再取消时领域异常翻译为业务错误码且不释放库存。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@ExtendWith(MockitoExtension.class)
class OrderCancelAppServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long ORDER_ID = 100L;
    private static final Long SKU_ID = 2001L;
    private static final String ORDER_NO = "2026122512000000010001";

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneId.of("Asia/Shanghai"));

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private InventoryPort inventoryPort;
    @Mock
    private OrderEventPort eventPublisher;

    private OrderCancelAppService cancelService;

    @BeforeEach
    void setUp() {
        cancelService = new OrderCancelAppService(
                orderRepository, inventoryPort, eventPublisher, CLOCK);
    }

    @Test
    void cancel_pendingOrder_updatesReleasesStockAndPublishesEvent() {
        Order order = pendingOrder();
        when(orderRepository.findById(ORDER_ID)).thenReturn(java.util.Optional.of(order));

        cancelService.cancel(USER_ID, ORDER_ID, "USER");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getCancelledAt()).isEqualTo(LocalDateTime.now(CLOCK));
        verify(orderRepository).update(order);
        verify(inventoryPort).releaseStock(eq(SKU_ID), eq(1), eq(ORDER_ID));
        verify(eventPublisher).publishOrderCancelled(order);
    }

    @Test
    void cancel_alreadyPaid_throwsBizAndDoesNotReleaseStock() {
        Order order = pendingOrder();
        order.markPaid("PAY-001", LocalDateTime.now(CLOCK));
        when(orderRepository.findById(ORDER_ID)).thenReturn(java.util.Optional.of(order));

        assertThatThrownBy(() -> cancelService.cancel(USER_ID, ORDER_ID, "TIMEOUT"))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getErrorCode().getCode())
                        .isEqualTo("203002"));

        verify(orderRepository, never()).update(any());
        verifyNoInteractions(inventoryPort, eventPublisher);
    }

    @Test
    void cancel_alreadyCancelled_isIdempotentWithoutSideEffects() {
        Order order = pendingOrder();
        order.cancel("USER", LocalDateTime.now(CLOCK));
        when(orderRepository.findById(ORDER_ID)).thenReturn(java.util.Optional.of(order));

        cancelService.cancel(USER_ID, ORDER_ID, "TIMEOUT");

        verify(orderRepository, never()).update(any());
        verifyNoInteractions(inventoryPort, eventPublisher);
    }

    private Order pendingOrder() {
        ReceiverInfo receiver = new ReceiverInfo(
                "张三", "13800000000", "浙江省", "杭州市", "西湖区", "文三路 1 号");
        OrderItem item = OrderItem.create(
                3001L, SKU_ID, "测试 SKU", null, java.util.Map.of(),
                Money.of(new java.math.BigDecimal("99.00")), 1);
        LocalDateTime deadline = LocalDateTime.now(CLOCK).plusMinutes(30);
        Order order = Order.create(
                USER_ID, "idem-key-1", new OrderNo(ORDER_NO),
                List.of(item), Money.zero(), Money.zero(), receiver,
                null, deadline);
        order.assignId(ORDER_ID);
        return order;
    }
}
