package com.juny.mall.bff.admin.controller;

import com.juny.mall.comm.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 健康检查：返回统一响应体 Result，同时验证 mall-comm 依赖已正确引入。
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of(
                "service", "bff-admin",
                "status", "UP",
                "time", LocalDateTime.now().toString()
        ));
    }
}