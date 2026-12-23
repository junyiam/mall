package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/21
 */
public record ListAdminSkusRequest(
        @NotNull @Positive Long productId
) implements Serializable {}
