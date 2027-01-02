package com.juny.mall.product.application.port.command;

/**
 * 库存服务命令端口（下游写——Dubbo）。
 * <p>
 * 调用 inventory 服务的写操作——防腐层翻译（api DTO -> 库存服务 DTO）。
 * <p>
 * Created by jun.Y on 2027/1/1
 */
public interface InventoryCommandPort {

    /**
     * 初始化 SKU 库存。
     *
     * @param skuId        SKU ID
     * @param initialStock 初始库存
     * @param warehouseId  仓库 ID（默认主仓传 0L）
     */
    void initializeStock(Long skuId, int initialStock, Long warehouseId);
}
