package com.juny.mall.inventory.api.dto.request;


import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record GetSnapshotRequest(
        @NotNull Long skuId,
        Long warehouseId
) implements Serializable {
    public GetSnapshotRequest {
        if (warehouseId == null) warehouseId = 0L;
    }
}
