package com.juny.mall.inventory.provider.domain.repository;


import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;

import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
public interface InventoryRepository {

    /** 按 skuId + warehouseId 查询，加行锁 For Update */
    Optional<Inventory> findBySkuIdForUpdate(SkuId skuId, Long warehouseId);

    /** 按 skuId + warehouseId 查询，不加锁， 用于快照查询 */
    Optional<Inventory> findBySkuId(SkuId skuId, Long warehouseId);

    void add(Inventory inventory);

    /** 使用乐观锁更新 */
    void update(Inventory inventory);
}
