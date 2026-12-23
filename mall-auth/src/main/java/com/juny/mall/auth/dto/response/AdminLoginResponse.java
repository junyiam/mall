package com.juny.mall.auth.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 * 管理员登录响应。
 * Created by jun.Y on 2026/12/13
 */
public record AdminLoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        Long adminId,
        String userName,
        String realName,
        List<String> permissions
) implements Serializable {}
