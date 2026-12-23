package com.juny.mall.inventory.provider.infrastructure.persistence.converter;


import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Mapper(componentModel = "spring")
public interface InventoryPoConverter {

    @Mapping(target = "id", source = "id")
    @Mapping(target = "skuId", source = "skuId.value")
    InventoryPO toPO(Inventory inventory);

    default Inventory toDomain(InventoryPO po) {
        return Inventory.reconstitute(
                po.getId(),
                new SkuId(po.getSkuId()),
                po.getWarehouseId(),
                po.getAvailableStock(),
                po.getLockedStock(),
                po.getSoldStock(),
                po.getVersion()
        );
    }
}
