package com.juny.mall.inventory.provider.repository;


import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import com.juny.mall.inventory.provider.domain.repository.InventoryRepository;
import com.juny.mall.inventory.provider.infrastructure.persistence.converter.InventoryPoConverter;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class InventoryRepositoryImpl implements InventoryRepository {

    private final InventoryMapper inventoryMapper;
    private final InventoryPoConverter converter;
    private final Clock clock;

    @Override
    public Optional<Inventory> findBySkuIdForUpdate(SkuId skuId, Long warehouseId) {
        InventoryPO po = inventoryMapper.selectForUpdate(skuId.value(), warehouseId);
        return Optional.ofNullable(po).map(converter::toDomain);
    }

    @Override
    public Optional<Inventory> findBySkuId(SkuId skuId, Long warehouseId) {
        InventoryPO po = inventoryMapper.selectBySkuId(
                skuId.value(), warehouseId);
        return Optional.ofNullable(po).map(converter::toDomain);
    }

    @Override
    public void add(Inventory inventory) {
        InventoryPO po = converter.toPO(inventory);
        LocalDateTime now = LocalDateTime.now(clock);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        inventoryMapper.insert(po);
        // 回写生成的 ID 给领域对象
        inventory.assignId(po.getId());
    }

    @Override
    public void update(Inventory inventory) {
        InventoryPO po = converter.toPO(inventory);
        // version 来自  Inventory 领域对象，reconstitute 时从 InventoryPO 填充
        po.setVersion(inventory.getVersion());
        po.setUpdatedAt(LocalDateTime.now(clock));
        int affected = inventoryMapper.updateById(po);
        if (affected == 0) {
            log.warn("inventory update conflict, skuId={}, expectedVersion={}",
                    inventory.getSkuId().value(), inventory.getVersion());
            throw new SystemException(InventoryErrorCode.INVENTORY_CONCURRENT_CONFLICT);
        }
    }
}
