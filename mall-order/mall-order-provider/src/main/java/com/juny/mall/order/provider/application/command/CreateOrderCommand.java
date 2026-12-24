package com.juny.mall.order.provider.application.command;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/24
 */
public record CreateOrderCommand(
        Long userId,
        String idempotencyKey,
        Long addressId,
        List<OrderLine> lines,
        String remark
) implements Serializable {
    public record OrderLine(Long skuId, int quantity) implements Serializable {}
}
