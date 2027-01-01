package com.juny.mall.product.application.port;


import com.juny.mall.inventory.api.dto.response.InventorySnapshotResponse;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
public interface InventoryPort extends com.juny.mall.product.application.port.command.InventoryCommandPort {

    InventorySnapshotResponse getSnapshot(Long skuId, Long warehouseId);
}
