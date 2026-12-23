package com.juny.mall.inventory.api.dto.request;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record InitializeStockRequest(
        @NotNull
        Long skuId,

        @NotNull
        @Min(0)
        Integer initialStock,

        Long warehouseId

) implements Serializable {
    public InitializeStockRequest {
        if (warehouseId == null) warehouseId = 0L;
    }
}
