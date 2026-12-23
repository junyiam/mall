package com.juny.mall.order.api;


import com.juny.mall.order.api.dto.request.*;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.api.dto.response.OrderPageResponse;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public interface OrderAPi {

    /**
     * 创建订单。
     * 幂等：同一 userId + idempotencyKey 重复调用返回同一订单。
     * 内部同步锁定库存（调 mall-inventory-provider），锁定失败返回 403001。
     */
    OrderDetailResponse createOrder(CreateOrderRequest request);

    /**
     * 取消订单。幂等：已取消订单重复取消返回成功。
     * 同步释放已锁定库存。
     */
    OrderDetailResponse cancelOrder(CancelOrderRequest request);

    /**
     * 支付成功确认。由支付回调触发。
     * 幂等：已支付订单重复确认返回成功。
     * 同步确认库存。
     */
    OrderDetailResponse confirmOrder(ConfirmPayRequest request);

    /**
     * 查询订单详情
     */
    OrderDetailResponse getOrder(GetOrderRequest request);

    /**
     * 分页查询订单列表
     */
    OrderPageResponse listOrders(ListOrderRequest request);
}
