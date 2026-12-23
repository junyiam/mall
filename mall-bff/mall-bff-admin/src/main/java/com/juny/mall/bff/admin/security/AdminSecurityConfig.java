package com.juny.mall.bff.admin.security;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.comm.api.ApiResponse;
import com.juny.mall.comm.api.CommonErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 *
 * Created by jun.Y on 2026/12/14
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class AdminSecurityConfig {

    private final Environment environment;
    private final JwtAuthenticationFilter jwtFilter;
    private final ObjectMapper objectMapper;
    private final BffPermissionEvaluator bffPermissionEvaluator;

    /**
     * 显式挂载自定义 PermissionEvaluator。
     * 注意：@EnableMethodSecurity 默认使用 DenyAllPermissionEvaluator，
     * 不会自动拾取容器中的 PermissionEvaluator bean，不注册则 hasPermission 恒为 false。
     */
    @Bean
    public MethodSecurityExpressionHandler methodSecurityExpressionHandler() {
        DefaultMethodSecurityExpressionHandler handler =
                new DefaultMethodSecurityExpressionHandler();
        handler.setPermissionEvaluator(bffPermissionEvaluator);
        return handler;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Swagger 仅在非 prod 环境开放；prod 下接口文档路径同样需要认证
        boolean swaggerEnabled = !environment.matchesProfiles("prod");

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 所有 matcher 必须在同一个 authorizeHttpRequests 块内、且 anyRequest 放在最后，
                // 分两块配置会触发 "Can't configure requestMatchers after anyRequest" 启动异常
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/actuator/health", "/actuator/info", "/health").permitAll();
                    if (swaggerEnabled) {
                        auth.requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**", "/swagger-resources/**",
                                "/webjars/**").permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                writeError(res, CommonErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler(((req, res, ex) ->
                                writeError(res, CommonErrorCode.FORBIDDEN))));
        return http.build();
    }

    private void writeError(HttpServletResponse response, CommonErrorCode code) throws IOException {
        response.setStatus(code.getHttpStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.fail(code)));
    }
}
