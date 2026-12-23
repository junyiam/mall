package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 后台批量修改 SKU 请求。
 * 每个 SKU 可修改 price、marketPrice、stock、lowStockThreshold，
 * 各字段均可选——为 null 表示不修改该字段。
 * 幂等键由前端生成（UUID），重复提交用同一幂等键防重。
 * Created by jun.Y on 2026/12/21
 */
public record AdminBatchUpdateSkuRequest(
        @NotNull Long productId,

        @NotEmpty @Size(max = 100, message = "单次最多更新100个SKU")
        List<@Valid AdminSkuUpdateItem> items,

        @NotBlank @Size(max = 64) String batchIdempotencyKey,

        @NotBlank @Size(max = 256) String reason
) {
    public record AdminSkuUpdateItem(
            @NotNull Long skuId,

            @DecimalMin(value = "0.01", message = "价格必须大于0")
            @Digits(integer = 16, fraction = 2)
            BigDecimal price,

            @DecimalMin(value = "0.01", message = "划线价必须大于0")
            @Digits(integer = 16, fraction = 2)
            BigDecimal marketPrice,

            @Min(value = 0, message = "库存不能为负数")
            Integer stock,

            @Min(value = 0, message = "预警值不能为负数")
            Integer lowStockThreshold
    ) {}
}