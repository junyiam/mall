package com.juny.mall.auth.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
public record AdminLoginRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(max = 64)
        String username,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 64, message = "密码长度必须在 6~64 位之间")
        String password
) implements Serializable {}
