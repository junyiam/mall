package com.juny.mall.bff.admin.security;


import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/14
 */
@Component
public class BffPermissionEvaluator implements PermissionEvaluator {

    @Override
    public boolean hasPermission(Authentication auth, Object target, Object permission) {
        if (auth == null || !(auth.getPrincipal() instanceof JwtUser user)) {
            return false;
        }
        String required = target + ":" + permission;
        return user.permissions().contains(required);
    }

    @Override
    public boolean hasPermission(Authentication auth, Serializable targetId,
                                 String targetType, Object permission) {
        return hasPermission(auth, targetType, permission);
    }
}
