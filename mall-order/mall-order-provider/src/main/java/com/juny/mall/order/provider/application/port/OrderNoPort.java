package com.juny.mall.order.provider.application.port;

/**
 * 订单号生成端口。应用层只依赖此接口，不直接依赖基础设施的生成器实现。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
public interface OrderNoPort {

    /**
     * 生成 22 位纯数字订单号。
     */
    String nextOrderNo();
}
