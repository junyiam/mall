package com.juny.mall.inventory.provider.repository;


import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import com.juny.mall.inventory.provider.infrastructure.persistence.converter.InventoryPoConverter;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryRepositoryImplTest {

    private static final Long SKU_ID = 10001L;
    private static final Long WAREHOUSE_ID = 0L;
    private static final Long INVENTORY_ID = 90001L;

    /**
     * 固定时钟：2026-12-18T10:00:00Z，对应 Asia/Shanghai 18:00:00
     */
    private static final Instant FIXED_INSTANT =
            Instant.parse("2026-12-18T10:00:00Z");

    @Mock
    InventoryMapper inventoryMapper;
    @Mock
    InventoryPoConverter converter;

    Clock fixedClock;
    InventoryRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        repository = new InventoryRepositoryImpl(
                inventoryMapper, converter, fixedClock);
    }

    // ==================== findBySkuIdForUpdate ====================

    @Test
    void findBySkuIdForUpdate_should_return_domain_when_record_exists() {
        InventoryPO po = poWithStock(100, 20, 10, 3);
        when(inventoryMapper.selectForUpdate(SKU_ID, WAREHOUSE_ID)).thenReturn(po);

        Inventory domain = Inventory.reconstitute(
                INVENTORY_ID, new SkuId(SKU_ID), WAREHOUSE_ID, 100, 20, 10, 3);
        when(converter.toDomain(po)).thenReturn(domain);

        Optional<Inventory> result = repository.findBySkuIdForUpdate(
                new SkuId(SKU_ID), WAREHOUSE_ID);

        assertThat(result).isPresent();
        assertThat(result.get().getAvailableStock()).isEqualTo(100);
        assertThat(result.get().getLockedStock()).isEqualTo(20);
        assertThat(result.get().getVersion()).isEqualTo(3);
        verify(inventoryMapper).selectForUpdate(SKU_ID, WAREHOUSE_ID);
        verify(converter).toDomain(po);
    }

    @Test
    void findBySkuIdForUpdate_should_return_empty_when_record_not_found() {
        when(inventoryMapper.selectForUpdate(SKU_ID, WAREHOUSE_ID)).thenReturn(null);

        Optional<Inventory> result = repository.findBySkuIdForUpdate(
                new SkuId(SKU_ID), WAREHOUSE_ID);

        assertThat(result).isEmpty();
        verify(converter, never()).toDomain(any());
    }

    // ==================== findBySkuId ====================

    @Test
    void findBySkuId_should_return_domain_when_record_exists() {
        InventoryPO po = poWithStock(50, 0, 0, 1);
        when(inventoryMapper.selectBySkuId(SKU_ID, WAREHOUSE_ID)).thenReturn(po);

        Inventory domain = Inventory.reconstitute(
                INVENTORY_ID, new SkuId(SKU_ID), WAREHOUSE_ID, 50, 0, 0, 1);
        when(converter.toDomain(po)).thenReturn(domain);

        Optional<Inventory> result = repository.findBySkuId(
                new SkuId(SKU_ID), WAREHOUSE_ID);

        assertThat(result).isPresent();
        assertThat(result.get().getAvailableStock()).isEqualTo(50);
        verify(inventoryMapper).selectBySkuId(SKU_ID, WAREHOUSE_ID);
    }

    @Test
    void findBySkuId_should_return_empty_when_record_not_found() {
        when(inventoryMapper.selectBySkuId(SKU_ID, WAREHOUSE_ID)).thenReturn(null);

        Optional<Inventory> result = repository.findBySkuId(
                new SkuId(SKU_ID), WAREHOUSE_ID);

        assertThat(result).isEmpty();
    }

    // ==================== add ====================

    @Test
    void add_should_set_timestamps_and_zero_version() {
        Inventory domain = Inventory.initialize(
                new SkuId(SKU_ID), WAREHOUSE_ID, 100);
        InventoryPO po = new InventoryPO();
        when(converter.toPO(domain)).thenReturn(po);

        repository.add(domain);

        ArgumentCaptor<InventoryPO> captor = ArgumentCaptor.forClass(InventoryPO.class);
        verify(inventoryMapper).insert(captor.capture());
        InventoryPO inserted = captor.getValue();

        LocalDateTime expectedNow = LocalDateTime.now(fixedClock);
        assertThat(inserted.getCreatedAt()).isEqualTo(expectedNow);
        assertThat(inserted.getUpdatedAt()).isEqualTo(expectedNow);
        assertThat(inserted.getVersion()).isEqualTo(0);
    }

    @Test
    void add_should_insert_converted_po() {
        Inventory domain = Inventory.initialize(
                new SkuId(SKU_ID), WAREHOUSE_ID, 100);
        InventoryPO po = poWithStock(100, 0, 0, 0);
        when(converter.toPO(domain)).thenReturn(po);

        repository.add(domain);

        verify(converter).toPO(domain);
        verify(inventoryMapper).insert(po);
    }

    // ==================== update 成功 ====================

    @Test
    void update_should_use_version_from_domain_and_set_updated_at() {
        Inventory domain = Inventory.reconstitute(
                INVENTORY_ID, new SkuId(SKU_ID), WAREHOUSE_ID, 80, 20, 0, 3);
        InventoryPO po = new InventoryPO();
        when(converter.toPO(domain)).thenReturn(po);
        when(inventoryMapper.updateById(po)).thenReturn(1);

        repository.update(domain);

        ArgumentCaptor<InventoryPO> captor = ArgumentCaptor.forClass(InventoryPO.class);
        verify(inventoryMapper).updateById(captor.capture());
        InventoryPO updated = captor.getValue();

        // version 来自领域对象，不是查库
        assertThat(updated.getVersion()).isEqualTo(3);
        // updatedAt 设为固定时钟的当前时间
        assertThat(updated.getUpdatedAt()).isEqualTo(LocalDateTime.now(fixedClock));
        // createdAt 不设置，保持 null，不进入 SQL 的 SET 子句
        assertThat(updated.getCreatedAt()).isNull();
    }

    @Test
    void update_should_not_query_database_for_version() {
        Inventory domain = Inventory.reconstitute(
                INVENTORY_ID, new SkuId(SKU_ID), WAREHOUSE_ID, 80, 20, 0, 3);
        InventoryPO po = new InventoryPO();
        when(converter.toPO(domain)).thenReturn(po);
        when(inventoryMapper.updateById(po)).thenReturn(1);

        repository.update(domain);

        // 关键验证：不查库拿 version
        verify(inventoryMapper, never()).selectBySkuId(any(), any());
        verify(inventoryMapper, never()).selectForUpdate(any(), any());
        verify(inventoryMapper, never()).selectById(any());
    }

    // ==================== update 版本冲突 ====================

    @Test
    void update_should_throw_concurrent_conflict_when_affected_zero() {
        Inventory domain = Inventory.reconstitute(
                INVENTORY_ID, new SkuId(SKU_ID), WAREHOUSE_ID, 80, 20, 0, 3);
        InventoryPO po = new InventoryPO();
        when(converter.toPO(domain)).thenReturn(po);
        when(inventoryMapper.updateById(po)).thenReturn(0);

        assertThatThrownBy(() -> repository.update(domain))
                .isInstanceOf(SystemException.class)
                .satisfies(e -> assertThat(((SystemException) e).getErrorCode())
                        .isEqualTo(InventoryErrorCode.INVENTORY_CONCURRENT_CONFLICT));
    }

    @Test
    void update_should_still_pass_version_to_po_even_on_conflict() {
        Inventory domain = Inventory.reconstitute(
                INVENTORY_ID, new SkuId(SKU_ID), WAREHOUSE_ID, 80, 20, 0, 7);
        InventoryPO po = new InventoryPO();
        when(converter.toPO(domain)).thenReturn(po);
        when(inventoryMapper.updateById(po)).thenReturn(0);

        assertThatThrownBy(() -> repository.update(domain))
                .isInstanceOf(SystemException.class);

        // 即使冲突，PO 的 version 仍被设置为 7，SQL 的 WHERE version=7 执行了但未命中
        assertThat(po.getVersion()).isEqualTo(7);
    }

    // ==================== 辅助方法 ====================

    private InventoryPO poWithStock(int available, int locked, int sold, int version) {
        InventoryPO po = new InventoryPO();
        po.setId(INVENTORY_ID);
        po.setSkuId(SKU_ID);
        po.setWarehouseId(WAREHOUSE_ID);
        po.setAvailableStock(available);
        po.setLockedStock(locked);
        po.setSoldStock(sold);
        po.setVersion(version);
        return po;
    }
}