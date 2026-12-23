package com.juny.mall.user.api.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/16
 */
public record GetAdminPermissionRequest(
        @NotNull(message = "管理员ID不能为空")
        @Positive(message = "管理员ID必须为正数")
        Long adminId
) implements Serializable {}
