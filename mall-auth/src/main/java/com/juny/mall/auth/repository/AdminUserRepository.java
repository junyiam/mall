package com.juny.mall.auth.repository;


import com.juny.mall.auth.persistence.po.AdminLoginLogPO;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
public interface AdminUserRepository {
    void saveLoginLog(AdminLoginLogPO log);
}
