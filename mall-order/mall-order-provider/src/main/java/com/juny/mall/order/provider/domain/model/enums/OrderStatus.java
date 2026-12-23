package com.juny.mall.order.provider.domain.model.enums;


import java.util.EnumSet;
import java.util.Set;

/**
 * 订单状态枚举。
 * <p>
 * <b>状态机</b>：
 * <pre>
 *   PENDING_PAYMENT ──pay──→ PAID ──fulfill──→ FULFILLING ──complete──→ COMPLETED
 *         │
 *         └──cancel──→ CANCELLED
 * </pre>
 * <p>
 * <b>终态</b>：{@code COMPLETED} 和 {@code CANCELLED} 是终态，不可再流转到其他状态。
 * <p>
 * <b>可支付</b>：只有 {@code PENDING_PAYMENT} 可支付。
 * <b>可取消</b>：只有 {@code PENDING_PAYMENT} 可取消——支付后不可取消（需走退款流程）。
 * <p>
 * <b>与 {@code mall-order-api.enums.OrderStatusEnum} 的关系</b>：
 * 领域枚举是权威定义，API 枚举是对外契约的镜像。
 * {@code OrderApiFacade} 做两者转换——领域枚举增加内部状态时不影响对外契约。
 * 当前两者值一致，但保留分离以便领域演化。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
public enum OrderStatus {
    /**
     * 待支付。订单创建后的初始状态，等待用户支付。
     * 超过 {@code payDeadline} 未支付则自动关闭（转 CANCELLED）。
     */
    PENDING_PAYMENT("待支付", false, true, true),

    /**
     * 已支付。支付回调确认后进入此状态。
     * 可发货进入，不可取消。
     */
    PAID("已支付", false, false, false),

    /**
     * 履约中。已发货，等待用户收货或自动确认。
     */
    FULFILLING("履约中", false, false, false),
    /**
     * 已完成。用户确认收货或超时或自动确认。终态。
     */
    COMPLETED("已完成", true, false, false),
    /**
     * 已取消。用户主动取消或超时自动关闭。终态。
     */
    CANCELLED("已取消", true, false, false);

    private final String description;
    private final boolean terminal;
    private final boolean cancellable;
    private final boolean payable;

    OrderStatus(String description, boolean terminal, boolean cancellable, boolean payable) {
        this.description = description;
        this.terminal = terminal;
        this.cancellable = cancellable;
        this.payable = payable;
    }

    // ==================== 状态属性 ====================

    public String getDescription() {
        return description;
    }

    /**
     * 是否终态——终态不可再流转
     */
    public boolean isTerminal() {
        return terminal;
    }

    /**
     * 是否可取消──仅 PENDING_PAYMENT 可取消
     */
    public boolean isCancellable() {
        return cancellable;
    }

    /**
     * 是否可支付——仅 PENDING_PAYMENT 可支付
     */
    public boolean isPayable() {
        return payable;
    }

    // ==================== 状态流转规则 ====================

    /**
     * 从当前状态可以流转到的目标状态集合。
     * <p>
     * 状态机定义：
     * <ul>
     *     <li>PENDING_PAYMENT → PAID（支付）、CANCELLED（取消/超时）</li>
     *     <li>PAID → FULFILLING（发货）</li>
     *     <li>FULFILLING → COMPLETED（确认收货）</li>
     *     <li>COMPLETED / CANCELLED → 无（终态）</li>
     * </ul>
     * 返回不可变，调用方无法修改。
     */
    public Set<OrderStatus> allowedTransactions() {
        return switch (this) {
            case PENDING_PAYMENT -> EnumSet.of(PAID, CANCELLED);
            case PAID -> EnumSet.of(FULFILLING);
            case FULFILLING -> EnumSet.of(COMPLETED);
            case COMPLETED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    // ==================== 静态工厂：从字符串解析 ====================

    public static OrderStatus of(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("order status must not be blank");
        }
        try {
            return OrderStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "unknown order status: " + value, e);
        }
    }

    /**
     * 判断能否流转到目标状态。
     * 用于聚合根的状态机方法中做前置校验。
     *
     * @param target 目标状态
     * @return true 表示允许流转
     */
    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return allowedTransactions().contains(target);
    }

    /**
     * 校验能否流转到目标状态，不允许则抛异常。
     * 聚合根的状态机方法可以直接调用此方法，避免重复写 if 判断。
     *
     * @param target 目标状态
     * @throws IllegalStateException 不允许流转时抛出
     */
    public void assertTransitionTo(OrderStatus target) {
        if (!canTransitionTo(target)) {
            throw new IllegalStateException(
                    "订单状态[" + this + "]不允许流转到[" + target + "], "
                            + "允许的目标状态：" + allowedTransactions());
        }
    }
}
