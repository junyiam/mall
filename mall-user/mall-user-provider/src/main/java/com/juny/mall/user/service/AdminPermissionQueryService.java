package com.juny.mall.user.service;


import com.juny.mall.user.repository.AdminPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 管理员权限查询服务。
 * 权限查询是纯读，不涉及事务和业务规则，直接委派 Repository。
 * Created by jun.Y on 2026/12/16
 */
@Service
@RequiredArgsConstructor
public class AdminPermissionQueryService {

    private final AdminPermissionRepository adminPermissionRepository;

    public List<String> listPermissions(Long adminId) {
        return adminPermissionRepository.listPermissionCodes(adminId);
    }
}
