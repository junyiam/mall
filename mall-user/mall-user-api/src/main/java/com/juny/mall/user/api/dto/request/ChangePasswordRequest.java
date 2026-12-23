package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record ChangePasswordRequest(
        @NotNull Long userId,
        @NotNull String userType,

        /* 原密码。C 端短信登录用户首次设置密码时可为 null */
        String oldPassword,

        @NotBlank
        @Size(min = 6, max = 64, message = "新密码长度必须在6～64之间")
        String newPassword
) implements Serializable {}