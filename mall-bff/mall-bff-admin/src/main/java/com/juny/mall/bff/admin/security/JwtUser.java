package com.juny.mall.bff.admin.security;


import java.util.Set;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
public record JwtUser(
        Long userId,
        String userName,
        Set<String> permissions
) {}
