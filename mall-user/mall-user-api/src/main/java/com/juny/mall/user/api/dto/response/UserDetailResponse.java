package com.juny.mall.user.api.dto.response;

import java.io.Serializable;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record UserDetailResponse(
        Long userId,
        String username,
        String realName,
        String nickname,
        String phone,
        String email,
        String avatar,
        Integer status,
        LocalDateTime lastLoginAt,
        String lastLoginIp,
        LocalDateTime createdAt
) implements Serializable {}