package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record GetUserRequest(
        @NotNull Long userId,
        @NotBlank String userType   // ADMIN / CUSTOMER
) implements Serializable {}