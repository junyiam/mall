package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record GetLoginUserRequest(
        @NotBlank String username
) implements Serializable {}