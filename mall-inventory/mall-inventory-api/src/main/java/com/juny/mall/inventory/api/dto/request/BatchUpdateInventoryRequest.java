package com.juny.mall.inventory.api.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.io.Serializable;
import java.util.List;

/**
 * 批量更新库存请求。
 * 每个 item 中 stock 和 lowStockThreshold 均可为空
 * 为 null 表示不修改该字段， 非 null 表示设置为该值。
 * Created by jun.Y on 2026/12/20
 */
public record BatchUpdateInventoryRequest(
        @NotEmpty List<@Valid InventoryUpdateItem> items,

        @NotBlank @Size(max = 64) String batchIdempotencyKey,

        @NotBlank @Size(max = 256) String reason,

        @NotNull Long operatorId
) implements Serializable {
    public record InventoryUpdateItem(
            @NotNull Long skuId,

            Long warehouseId,

            /** 为 null 表示不修改库存；非 null 表示设置 available_stock 为该值 */
            @Min(value = 0, message = "库存不能为负数")
            Integer stock,

            /** 为 null 表示不修改预警值；非 null 表示设置预警值，允许 0 */
            @Min(value = 0, message = "预警值不能为负数")
            Integer lowStockThreshold
    ) implements Serializable {
        public InventoryUpdateItem {
            if (warehouseId == null) warehouseId = 0L;
        }
    }
}
