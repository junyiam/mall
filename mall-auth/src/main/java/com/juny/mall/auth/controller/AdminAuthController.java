package com.juny.mall.auth.controller;


import com.juny.mall.auth.dto.response.AdminLoginResponse;
import com.juny.mall.auth.dto.request.AdminLoginRequest;
import com.juny.mall.auth.service.AdminAuthService;
import com.juny.mall.comm.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@RestController
@RequestMapping("/api/auth/admin")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping("/login")
    public ApiResponse<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request,
                                                 HttpServletRequest httpRequest) {
        String clientIp = resolveClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        return ApiResponse.ok(adminAuthService.login(request, clientIp, userAgent));
    }

    private String resolveClientIp(HttpServletRequest httpRequest) {
        String xff = httpRequest.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return httpRequest.getRemoteAddr();
    }
}
