package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record BindSocialRequest(
        @NotNull(message = "消费者ID不能为空")
        Long customerId,

        @NotBlank(message = "平台标识不能为空")
        @Size(max = 16)
        String provider,

        @NotBlank(message = "openId不能为空")
        @Size(max = 128)
        String openId,

        @Size(max = 128)
        String unionId,

        @Size(max = 64)
        String nickname,

        @Size(max = 512)
        String avatar
) implements Serializable {}