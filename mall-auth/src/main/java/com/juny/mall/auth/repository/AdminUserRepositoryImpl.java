package com.juny.mall.auth.repository;


import com.juny.mall.auth.persistence.mapper.AdminLoginLogMapper;
import com.juny.mall.auth.persistence.po.AdminLoginLogPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Repository
@RequiredArgsConstructor
public class AdminUserRepositoryImpl implements AdminUserRepository {

    private final AdminLoginLogMapper loginLogMapper;

    @Override
    public void saveLoginLog(AdminLoginLogPO log) {
        loginLogMapper.insert(log);
    }
}
