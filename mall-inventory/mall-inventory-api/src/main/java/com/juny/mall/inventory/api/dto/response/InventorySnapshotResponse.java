package com.juny.mall.inventory.api.dto.response;


import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record InventorySnapshotResponse(
        Long skuId,
        Long warehouseId,
        int availableStock,
        int lockedStock,
        int soldStock
) implements Serializable {}