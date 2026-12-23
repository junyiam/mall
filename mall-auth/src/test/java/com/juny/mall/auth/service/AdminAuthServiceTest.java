package com.juny.mall.auth.service;

import com.juny.mall.auth.client.UserApiClient;
import com.juny.mall.auth.dto.request.AdminLoginRequest;
import com.juny.mall.auth.dto.response.AdminLoginResponse;
import com.juny.mall.auth.exception.AuthErrorCode;
import com.juny.mall.comm.jwt.JwtProperties;
import com.juny.mall.comm.jwt.JwtTokenProvider;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.user.api.dto.response.LoginUserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    @Mock UserApiClient userApiClient;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AdminLoginLogRecorder logRecorder;

    JwtTokenProvider tokenProvider;
    AdminAuthService service;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setJwtSecret("test-secret-must-be-at-least-32-bytes!!");
        props.setJwtIssuer("mall-auth");
        props.setJwtExpirationMinutes(120);
        tokenProvider = new JwtTokenProvider(props);
        service = new AdminAuthService(userApiClient, passwordEncoder,
                tokenProvider, logRecorder);
    }

    @Test
    void login_should_fail_when_user_not_found() {
        when(userApiClient.getUserForLogin("ghost")).thenReturn(null);

        AdminLoginRequest request = new AdminLoginRequest("ghost", "anyPassword");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1", "UA"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(AuthErrorCode.LOGIN_FAILED));

        verify(logRecorder).failure(null, "ghost", "USER_NOT_FOUND", "127.0.0.1", "UA");
        verify(userApiClient, never()).recordLoginFailure(any());
    }

    @Test
    void login_should_fail_when_account_disabled() {
        LoginUserResponse user = new LoginUserResponse(
                1L, "admin", "$2a$12$h", 0, 0, null);
        when(userApiClient.getUserForLogin("admin")).thenReturn(user);

        AdminLoginRequest request = new AdminLoginRequest("admin", "anyPassword");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1", "UA"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(AuthErrorCode.ACCOUNT_DISABLED));
    }

    @Test
    void login_should_fail_when_account_locked() {
        LoginUserResponse user = new LoginUserResponse(
                1L, "admin", "$2a$12$h", 1, 0, LocalDateTime.now().plusMinutes(10));
        when(userApiClient.getUserForLogin("admin")).thenReturn(user);

        AdminLoginRequest request = new AdminLoginRequest("admin", "anyPassword");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1", "UA"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(AuthErrorCode.ACCOUNT_LOCKED));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void login_should_record_failure_when_password_wrong() {
        LoginUserResponse user = new LoginUserResponse(
                1L, "admin", "$2a$12$h", 1, 0, null);
        when(userApiClient.getUserForLogin("admin")).thenReturn(user);
        when(passwordEncoder.matches("wrongPassword", "$2a$12$h")).thenReturn(false);

        AdminLoginRequest request = new AdminLoginRequest("admin", "wrongPassword");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1", "UA"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(AuthErrorCode.LOGIN_FAILED));

        verify(userApiClient).recordLoginFailure(1L);
        verify(logRecorder).failure(1L, "admin", "WRONG_PASSWORD", "127.0.0.1", "UA");
    }

    @Test
    void login_should_succeed_and_issue_token() {
        LoginUserResponse user = new LoginUserResponse(
                1L, "admin", "$2a$12$h", 1, 0, null);
        when(userApiClient.getUserForLogin("admin")).thenReturn(user);
        when(passwordEncoder.matches("correct", "$2a$12$h")).thenReturn(true);
        when(userApiClient.getAdminPermissions(1L))
                .thenReturn(List.of("product:CREATE", "product:VIEW"));

        AdminLoginRequest request = new AdminLoginRequest("admin", "correct");
        AdminLoginResponse response = service.login(request, "127.0.0.1", "UA");

        assertThat(response.token()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.adminId()).isEqualTo(1L);
        assertThat(response.userName()).isEqualTo("admin");
        assertThat(response.permissions()).containsExactlyInAnyOrder(
                "product:CREATE", "product:VIEW");

        verify(userApiClient).recordLoginSuccess(1L, "127.0.0.1");
        verify(logRecorder).success(1L, "admin", "127.0.0.1", "UA");
    }

    @Test
    void login_should_translate_rpc_failure_to_service_unavailable() {
        when(userApiClient.getUserForLogin("admin"))
                .thenThrow(new SystemException(AuthErrorCode.USER_SERVICE_UNAVAILABLE));

        AdminLoginRequest request = new AdminLoginRequest("admin", "anyPassword");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1", "UA"))
                .isInstanceOf(SystemException.class)
                .satisfies(e -> assertThat(((SystemException) e).getErrorCode())
                        .isEqualTo(AuthErrorCode.USER_SERVICE_UNAVAILABLE));
    }
}