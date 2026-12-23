package com.juny.mall.auth.service;


import com.juny.mall.auth.client.UserApiClient;
import com.juny.mall.auth.dto.response.AdminLoginResponse;
import com.juny.mall.auth.dto.request.AdminLoginRequest;
import com.juny.mall.auth.exception.AuthErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.jwt.JwtTokenProvider;
import com.juny.mall.user.api.dto.response.LoginUserResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final UserApiClient userApiClient;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AdminLoginLogRecorder logRecorder;

    public AdminLoginResponse login(AdminLoginRequest request, String clientIp, String userAgent) {
        LoginUserResponse user = userApiClient.getUserForLogin(request.username());

        // 1 用户不存在：统一 LOGIN_FAILED，不暴露用户是否存在
        if (user == null) {
            logRecorder.failure(null, request.username(),
                    "USER_NOT_FOUND", clientIp, userAgent);
            log.warn("admin login failed, username not found: {}", request.username());
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }

        // 2 账号禁用
        if (user.status() == 0) {
            logRecorder.failure(user.userId(), user.username(),
                    "ACCOUNT_DISABLED", clientIp, userAgent);
            throw new BizException(AuthErrorCode.ACCOUNT_DISABLED);
        }

        // 3 账号锁定：在密码校验之前检查，避免锁定期间消耗 BCrypt 算力
        if (isLocked(user)) {
            logRecorder.failure(user.userId(), user.username(),
                    "ACCOUNT_LOCKED", clientIp, userAgent);
            throw new BizException(AuthErrorCode.ACCOUNT_LOCKED);
        }

        // 4 密码校验：不匹配则回写失败次数，统一 LOGIN_FAILED
        if (!passwordEncoder.matches(request.password(), user.password())) {
            userApiClient.recordLoginFailure(user.userId());
            logRecorder.failure(user.userId(), user.username(),
                    "WRONG_PASSWORD", clientIp, userAgent);
            log.warn("admin login failed, wrong password: {}", request.username());
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }

        // 5 登录成功：回写登录状态、查询权限、签发 token
        userApiClient.recordLoginSuccess(user.userId(), clientIp);
        List<String> permissions = userApiClient.getAdminPermissions(user.userId());
        String token = tokenProvider.generateAdminToken(user.userId(),
                user.username(), permissions);

        logRecorder.success(user.userId(), user.username(), clientIp, userAgent);
        log.info("admin login success, userId={}, username={}", user.userId(), user.username());

        return new AdminLoginResponse(
                token, AuthConstants.TOKEN_TYPE_BEARER,
                tokenProvider.getExpiresInSeconds(),
                user.userId(),
                user.username(),
                null,       // realName 由 mall-user 的 getUser 接口提供
                permissions);
    }

    private boolean isLocked(LoginUserResponse user) {
        return user.lockedUntil() != null
                && user.lockedUntil().isAfter(LocalDateTime.now());
    }
}
