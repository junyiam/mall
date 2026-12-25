package com.juny.mall.user.api.dto.request;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
public record GetUserAddressRequest(
        @NotNull(message = "用户ID不能为空")
        @Positive(message = "用户ID必须为正数")
        Long customerId,

        @NotNull(message = "地址ID不能为空")
        @Positive(message = "地址ID必须为正数")
        Long addressId
) implements Serializable {}
