package com.juny.mall.order.provider.application.port;


/**
 * 库存端口（防腐层）。
 * 应用层依赖此接口而非 mall-inventory-api 的 DTO─
 * 外部契约变更只改 InventoryApiClient，应用层不动。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
public interface InventoryPort {

    /**
     * 锁定库存，失败抛 BizException(INVENTORY_LOCK_FAILED)
     */
    void lockStock(Long skuId, int quantity, Long orderId);

    /**
     * 释放已锁定库存（订单取消/超时）
     */
    void releaseStock(Long skuId, int quantity, Long orderId);

    /**
     * 确认扣减（支付成功，locked → sold）
     */
    void confirmStock(Long skuId, int quantity, Long orderId);
}
