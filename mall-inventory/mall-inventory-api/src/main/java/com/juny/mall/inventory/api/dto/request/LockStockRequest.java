package com.juny.mall.inventory.api.dto.request;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record LockStockRequest(
        @NotNull
        Long skuId,

        @NotNull @Min(1)
        Integer quantity,

        @NotNull
        Long orderId,

        Long warehouseId
) implements Serializable {
    public LockStockRequest {
        if (warehouseId == null) warehouseId = 0L;
    }
}
