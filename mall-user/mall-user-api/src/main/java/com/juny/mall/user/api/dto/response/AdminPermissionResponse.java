package com.juny.mall.user.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 * 管理员权限点集合
 * Created by jun.Y on 2026/12/16
 */
public record AdminPermissionResponse(
        List<String> permissions
) implements Serializable {
    public AdminPermissionResponse {
        if (permissions == null) {
            permissions = List.of();
        }
    }
}
