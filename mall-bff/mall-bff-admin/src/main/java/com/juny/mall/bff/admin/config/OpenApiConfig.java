package com.juny.mall.bff.admin.config;


import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/14
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI(@Value("${springdoc.api-docs.version:1.0.0}") String appVersion) {
        // 定义 Bearer JWT 安全方案
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");

        // 全局安全要求：所有接口默认关联该方案，UI 顶部出现 Authorize 按钮
        SecurityRequirement securityRequirement = new SecurityRequirement()
                .addList("bearer-key");

        return new OpenAPI()
                .info(new Info()
                        .title("Mall BFF Admin API")
                        .description("电商后台管理系统 BFF 接口文档")
                        .version(appVersion))
                .components(new Components()
                        .addSecuritySchemes("bearer-key", bearerScheme))
                .security(List.of(securityRequirement));
    }
}
