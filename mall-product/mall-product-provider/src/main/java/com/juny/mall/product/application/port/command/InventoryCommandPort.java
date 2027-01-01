package com.juny.mall.product.application.port.command;

/**
 *
 * Created by jun.Y on 2027/1/1
 */
public interface InventoryCommandPort {
    void initializeStock(Long skuId, int initialStock, Long warehouseId);
}
