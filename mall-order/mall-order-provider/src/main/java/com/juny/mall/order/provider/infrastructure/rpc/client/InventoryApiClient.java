package com.juny.mall.order.provider.infrastructure.rpc.client;


import com.juny.mall.inventory.api.InventoryApi;
import com.juny.mall.order.provider.application.port.InventoryPort;
import org.apache.dubbo.config.annotation.DubboReference;

/**
 * 库存中心客户端实现 InventoryPort，同时承担防腐层翻译。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
public class InventoryApiClient implements InventoryPort {

    /**
     * 库存中心库存不足错误码
     */
    private static final String INVENTORY_INSUFFICIENT = "207002";
    /**
     * 库存中心锁定库存不足错误码 207003
     */
    private static final String LOCK_INSUFFICIENT = "207003";

    @DubboReference(version = "1.0.0", timeout = 3000, retries = 0,
            cluster = "failfast", check = false)
    private InventoryApi inventoryApi;

    @Override
    public void lockStock(Long skuId, int quantity, Long orderId) {

    }

    @Override
    public void releaseStock(Long skuId, int quantity, Long orderId) {

    }

    @Override
    public void confirmStock(Long skuId, int quantity, Long orderId) {

    }
}
