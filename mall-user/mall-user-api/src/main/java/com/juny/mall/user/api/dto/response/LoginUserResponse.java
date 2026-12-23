package com.juny.mall.user.api.dto.response;

import java.io.Serializable;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record LoginUserResponse(
        Long userId,
        String username,
        String password,    // BCrypt 哈希
        Integer status,     // 1 启用 0 禁用
        Integer failedCount,
        LocalDateTime lockedUntil
) implements Serializable {}