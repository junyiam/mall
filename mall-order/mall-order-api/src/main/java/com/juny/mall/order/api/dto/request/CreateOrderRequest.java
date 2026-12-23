package com.juny.mall.order.api.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record CreateOrderRequest(
        @NotNull @Positive Long userId,
        @NotBlank @Size(max = 64) String idempotencyKey,
        @NotNull @Positive Long AddressId,
        @NotEmpty @Valid List<OrderLineInput> lines,
        @Size(max = 256) String remark
) implements Serializable {
    public record OrderLineInput(
            @NotNull @Positive Long skuId,
            @NotNull @Min(1) Integer quantity
    ) implements Serializable{}
}
