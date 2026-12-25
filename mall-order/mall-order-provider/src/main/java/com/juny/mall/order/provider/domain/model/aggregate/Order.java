package com.juny.mall.order.provider.domain.model.aggregate;


import com.juny.mall.order.provider.domain.exception.OrderDomainException;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.domain.model.valueobject.Money;
import com.juny.mall.order.provider.domain.model.valueobject.OrderNo;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单聚合根。
 * <p></p>
 * <b>状态机</b>：
 * <pre>
 *    PENDING_PAYMENT ──pay──→ PAID ──fulfill──→ FULFILLING ──complete──→ COMPLETED
 *           │
 *           └──cancel──→ CANCELLE
 * </pre>
 * 支付后不可取消，已完成不可再支付。
 * <p>
 * <b>不变量</b>：{@code payAmount = totalAmount - discountAMount + freightAmount}，
 * {@code totalAmount} 由明细小计求和得出。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
public class Order {

    private Long id;
    private OrderNo orderNo;
    private Long userId;
    private String idempotencyKey;
    private OrderStatus status;
    private List<OrderItem> items;
    private Money totalAmount;
    private Money discountAmount;
    private Money freightAmount;
    private Money payAmount;
    private ReceiverInfo receiverInfo;
    private String remark;
    private LocalDateTime payDeadline;
    private LocalDateTime paidAt;
    private LocalDateTime cancelledAt;
    private String cancelReason;
    private LocalDateTime finishedAt;
    private int version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Order() {
    }

    public static Order create(Long userId, String idempotencyKey, OrderNo orderNo,
                               List<OrderItem> items, Money discountAmount,
                               Money freightAmount, ReceiverInfo receiverInfo,
                               String remark, LocalDateTime payDeadline) {
        if (items == null || items.isEmpty()) {
            throw new OrderDomainException("订单明细不能为空");
        }
        if (receiverInfo == null) {
            throw new OrderDomainException("收货地址不能为空");
        }
        Money total = items.stream()
                .map(OrderItem::subtotal)
                .reduce(Money.zero(), Money::add);
        Money discount = discountAmount == null ? Money.zero() : discountAmount;
        Money freight = freightAmount == null ? Money.zero() : freightAmount;
        Money pay = new Money(total.amount().subtract(discount.amount()).add(freight.amount()));
        if (pay.amount().compareTo(BigDecimal.ZERO) < 0) {
            throw new OrderDomainException("应付金额不能为负");
        }

        Order order = new Order();
        order.orderNo = orderNo;
        order.userId = userId;
        order.idempotencyKey = idempotencyKey;
        order.status = OrderStatus.PENDING_PAYMENT;
        order.items = new ArrayList<>(items);
        order.totalAmount = total;
        order.discountAmount = discount;
        order.freightAmount = freight;
        order.payAmount = pay;
        order.receiverInfo = receiverInfo;
        order.remark = remark;
        order.payDeadline = payDeadline;
        order.version = 0;
        order.createdAt = LocalDateTime.now();
        order.updatedAt = order.createdAt;
        return order;
    }

    public static Order reconstitute(Long id, OrderNo orderNo, Long userId,
                                     String idempotencyKey, OrderStatus status,
                                     List<OrderItem> items, Money totalAmount,
                                     Money discountAmount, Money freightAmount,
                                     Money payAmount, ReceiverInfo receiverInfo,
                                     String remark, LocalDateTime payDeadline,
                                     LocalDateTime paidAt, LocalDateTime cancelledAt,
                                     String cancelReason, LocalDateTime finishedAt,
                                     int version, LocalDateTime createdAt,
                                     LocalDateTime updatedAt) {
        Order order = new Order();
        order.id = id;
        order.orderNo = orderNo;
        order.userId = userId;
        order.idempotencyKey = idempotencyKey;
        order.status = status;
        order.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
        order.totalAmount = totalAmount;
        order.discountAmount = discountAmount;
        order.freightAmount = freightAmount;
        order.payAmount = payAmount;
        order.receiverInfo = receiverInfo;
        order.remark = remark;
        order.payDeadline = payDeadline;
        order.paidAt = paidAt;
        order.cancelledAt = cancelledAt;
        order.cancelReason = cancelReason;
        order.finishedAt = finishedAt;
        order.version = version;
        order.createdAt = createdAt;
        order.updatedAt = updatedAt;
        return order;
    }

    public void assignId(Long id) {
        if (this.id != null) throw new OrderDomainException("orderId already assigned");
        this.id = id;
    }

    // ==================== 状态机 ====================

    /**
     * 支付成功：PENDING_PAYMENT → PAID。
     * 只有待支付订单可支付; 已支付订单重复调用抛异常（幂等由应用层处理）。
     */
    public void markPaid(String paymentNo, LocalDateTime paidAt) {
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new OrderDomainException(
                    "订单状态[" + status + "]不允许支付，仅 PENDING_PAYMENT 可支付");
        }
        // 使用应用层传入的统一时钟时间，而非 LocalDateTime.now()，避免时区不一致
        if (paidAt.isAfter(payDeadline)) {
            throw new OrderDomainException("订单已超过支付截止时间");
        }
        this.status = OrderStatus.PAID;
        this.paidAt = paidAt;
        this.updatedAt = paidAt;
    }

    /**
     * 取消订单：PENDING_PAYMENT → CANCELLED。
     * 已支付订单不可取消（需走退款流程）;已取消订单重复取消视为幂等。
     */
    public void cancel(String reason, LocalDateTime cancelAt) {
        if (status == OrderStatus.CANCELLED) {
            return; // 幂等
        }
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new OrderDomainException(
                    "订单状态[" + status + "]不允许取消，仅 PENDING_PAYMENT 可取消");
        }
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = cancelAt;
        this.cancelReason = reason;
        this.updatedAt = cancelAt;
    }

    /**
     * 超时关闭：与取消相同的状态流转，原因固定为 TIMEOUT
     */
    public void closeOnTimeout(LocalDateTime now) {
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new OrderDomainException(
                    "订单状态[" + status + "]不允许超时关闭");
        }
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = now;
        this.cancelReason = "TIMEOUT";
        this.updatedAt = now;
    }

    public void fulfill() {
        if (status != OrderStatus.PAID) {
            throw new OrderDomainException(
                    "订单状态[" + status + "]不允许发货");
        }
        this.status = OrderStatus.FULFILLING;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete() {
        if (status != OrderStatus.FULFILLING) {
            throw new OrderDomainException(
                    "订单状态[" + status + "]不允许完成");
        }
        this.status = OrderStatus.COMPLETED;
        this.finishedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void incrementVersion() {
        this.version++;
    }

    // ==================== 只读访问 ====================

    public Long getId() {
        return id;
    }

    public OrderNo getOrderNo() {
        return orderNo;
    }

    public Long getUserId() {
        return userId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public Money getTotalAmount() {
        return totalAmount;
    }

    public Money getDiscountAmount() {
        return discountAmount;
    }

    public Money getFreightAmount() {
        return freightAmount;
    }

    public Money getPayAmount() {
        return payAmount;
    }

    public ReceiverInfo getReceiverInfo() {
        return receiverInfo;
    }

    public String getRemark() {
        return remark;
    }

    public LocalDateTime getPayDeadline() {
        return payDeadline;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public int getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
