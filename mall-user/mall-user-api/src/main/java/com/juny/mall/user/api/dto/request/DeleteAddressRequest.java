package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record DeleteAddressRequest(
        @NotNull @Positive Long customerId,
        @NotNull @Positive Long addressId
) implements Serializable {}