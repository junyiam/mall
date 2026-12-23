package com.juny.mall.user.service;


import com.juny.mall.user.infrastructure.persistence.po.AdminUserPO;
import com.juny.mall.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Service
@RequiredArgsConstructor
public class LoginUserQueryService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;

    private final UserRepository userRepository;

    /**
     * 返回登录所需数据。用户不存在返回 null，不抛异常。
     */
    public AdminUserPO getAdminForLogin(String username) {
        return userRepository.findAdminForLogin(username).orElse(null);
    }

    /**
     * 记录登录失败：累加失败次数，达到阈值锁定。
     * 锁定后重置 failedCount 为 0，避免锁定解除后第一次失败就再次锁定。
     */
    public void recordLoginFailure(Long adminId) {
        AdminUserPO admin = userRepository.findAdminForLoginById(adminId);
        if (admin == null) return;
        int failed = admin.getFailedCount() + 1;
        admin.setFailedCount(failed);
        if (failed >= MAX_FAILED_ATTEMPTS) {
            admin.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            admin.setFailedCount(0);
        }
        userRepository.updateAdminLoginState(admin);
    }

    public void recordLoginSuccess(Long adminId, String clientIp) {
        AdminUserPO admin = userRepository.findAdminForLoginById(adminId);
        if (admin == null) return;
        admin.setFailedCount(0);
        admin.setLockedUntil(null);
        userRepository.updateAdminLoginState(admin);
        userRepository.updateAdminLastLogin(adminId, clientIp);
    }
}