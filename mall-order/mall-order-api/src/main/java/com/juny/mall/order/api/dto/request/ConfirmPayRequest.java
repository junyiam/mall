package com.juny.mall.order.api.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record ConfirmPayRequest(
        @NotNull @Positive Long orderId,
        @NotBlank @Size(max = 64) String paymentNo,
        @NotBlank @Size(max = 64) String idempotencyKey
) implements Serializable {}
