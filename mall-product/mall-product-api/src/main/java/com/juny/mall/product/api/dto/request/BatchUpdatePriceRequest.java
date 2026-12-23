package com.juny.mall.product.api.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 批量更新 SKU 价格。
 * 只改 price 和 marketPrice，不涉及 SKU 增删——在售商品可以改价格。
 * price/marketPrice 为 null 时不修改对应字段（保持原值），每项至少传一个。
 * Created by jun.Y on 2026/12/21
 */
public record BatchUpdatePriceRequest(
        @NotNull Long productId,

        @NotEmpty List<@Valid PriceUpdateItem> items
) implements Serializable {
    public record PriceUpdateItem(
            @NotNull Long skuId,

            @DecimalMin(value = "0.01", message = "价格必须大于0")
            @Digits(integer = 16, fraction = 2)
            BigDecimal price,

            @DecimalMin(value = "0.01", message = "划线价必须大于0")
            @Digits(integer = 16, fraction = 2)
            BigDecimal marketPrice
    ) implements Serializable {}
}