package com.juny.mall.bff.admin.security;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.jwt.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * 解析 Bearer JWT 并填充 SecurityContext。
 * <p>
 * 非 admin 类型 token、缺 userId、验签失败均不中断请求，只清空安全上下文后继续放行，
 * 由 {@code AdminSecurityConfig} 的 authenticationEntryPoint 统一返回 401；
 * 过滤链全程只允许放行一次。
 * Created by jun.Y on 2026/12/14
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(AuthConstants.AUTH_HEADER);
        if (header != null && header.startsWith(AuthConstants.BEARER_PREFIX)) {
            authenticate(header.substring(AuthConstants.BEARER_PREFIX.length()), request);
        }

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(AuthConstants.MDC_OPERATOR_ID);
        }
    }

    private void authenticate(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtTokenProvider.verify(token);

            // 核心校验：只有 ADMIN 类型的 token 可以访问后台 BFF
            String userType = claims.get(AuthConstants.CLAIM_USER_TYPE, String.class);
            if (!AuthConstants.USER_TYPE_ADMIN.equals(userType)) {
                log.warn("non-admin token reject, userType={}, uri={}, traceId={}",
                        userType, request.getRequestURI(),
                        MDC.get(AuthConstants.MDC_TRACE_ID));
                SecurityContextHolder.clearContext();
                return;
            }

            Long userId = claims.get(AuthConstants.CLAIM_USER_ID, Long.class);
            if (userId == null) {
                log.warn("token missing userId, uri={}", request.getRequestURI());
                SecurityContextHolder.clearContext();
                return;
            }
            String userName = claims.get(AuthConstants.CLAIM_USER_NAME, String.class);
            @SuppressWarnings("unchecked")
            List<String> perms = claims.get(AuthConstants.CLAIM_PERMISSIONS, List.class);
            Set<String> permissions = perms == null ? Set.of() : Set.copyOf(perms);

            JwtUser user = new JwtUser(userId, userName, permissions);
            var auth = new UsernamePasswordAuthenticationToken(
                    user, null,
                    permissions.stream().map(SimpleGrantedAuthority::new).toList());
            SecurityContextHolder.getContext().setAuthentication(auth);
            MDC.put(AuthConstants.MDC_OPERATOR_ID, String.valueOf(userId));
        } catch (Exception e) {
            // 签名无效、issuer 不匹配、token 过期，统一清空上下文，交由 EntryPoint 返回 401
            log.warn("jwt verify failed, uri={}, reason={}",
                    request.getRequestURI(), e.getMessage());
            SecurityContextHolder.clearContext();
        }
    }
}
