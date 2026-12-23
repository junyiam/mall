package com.juny.mall.order.api.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record GetOrderRequest(
        @NotNull @Positive Long userId,
        @NotNull @Positive Long orderId
) implements Serializable {}
