package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record UpdateProfileRequest(
        @NotNull
        Long userId,

        @NotNull
        String userType,  // ADMIN / CUSTOMER

        @Size(max = 64)
        String nickname,

        @Size(max = 512)
        String avatar,

        @Email
        @Size(max = 128)
        String email,

        Integer gender,

        LocalDate birthday
) implements Serializable {}