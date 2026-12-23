package com.juny.mall.inventory.api.dto.request;


import jakarta.validation.constraints.NotEmpty;

import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/20
 */
public record BatchGetInventorySnapshotRequest(
        @NotEmpty(message = "SKU ID列表不能为空")
        List<Long> skuIds,

        Long warehouseId
) implements Serializable {
    public BatchGetInventorySnapshotRequest {
        if (warehouseId == null) warehouseId = 0L;
    }
}
