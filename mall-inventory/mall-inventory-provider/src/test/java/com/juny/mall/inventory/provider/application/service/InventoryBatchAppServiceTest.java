package com.juny.mall.inventory.provider.application.service;

import com.juny.mall.inventory.api.dto.request.BatchGetInventorySnapshotRequest;
import com.juny.mall.inventory.api.dto.response.BatchGetInventorySnapshotResponse;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryBatchAppServiceTest {

    @Mock
    private InventoryMapper inventoryMapper;

    @InjectMocks
    private InventoryBatchAppService batchService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(batchService, "defaultLowStockThreshold", 10);
    }

    @Test
    void batchGetSnapshot_shouldUseGlobalDefaultThresholdWhenSkuThresholdIsNullOrRowMissing() {
        InventoryPO po = new InventoryPO();
        po.setSkuId(1L);
        po.setWarehouseId(0L);
        po.setAvailableStock(8);
        po.setLockedStock(2);
        po.setSoldStock(1);
        po.setLowStockThreshold(null);
        when(inventoryMapper.selectBySkuIds(List.of(1L, 2L), 0L))
                .thenReturn(List.of(po));

        BatchGetInventorySnapshotResponse response = batchService.batchGetSnapshot(
                new BatchGetInventorySnapshotRequest(List.of(1L, 2L), 0L));

        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(0).availableStock()).isEqualTo(8);
        assertThat(response.items().get(0).lowStockThreshold()).isEqualTo(10);
        assertThat(response.items().get(1).availableStock()).isZero();
        assertThat(response.items().get(1).lowStockThreshold()).isEqualTo(10);
    }
}
