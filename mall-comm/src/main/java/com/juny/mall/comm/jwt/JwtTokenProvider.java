package com.juny.mall.comm.jwt;


import com.juny.mall.comm.auth.AuthConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * JWT 签发与验签的统一实现。
 * <p>
 * <b>使用方</b>：
 * <ul>
 *     <li>mall-auth：签发管理员和 C 端 token（generateAdmintoken / generateCustomerToken）</li>
 *     <li>mall-bff-admin：验签管理员 token (verify)，并校验 userType == ADMIN</li>
 *     <li>mall-bff-customer（未来）：验签 C 端 token（verify），并校验 userType == CUSTOMER</li>
 * </ul>
 * <p>
 * <b>设计要点</b>：
 * <ul>
 *     <li>不依赖 Spring 注解，通过构造器接收 JwtProperties，便于单元测试直接 new</li>
 *     <li>注入 {@link Clock}，测试可注入固定时钟验证过期逻辑</li>
 *     <li>签发时写入 userId、userName、userType、permissions 四个 claims</li>
 *     <li>验签时强制校验 issuer, 防止跨服务误用 token</li>
 *     <li>密钥长度不足 32 字节时构造器抛 IllegalStateException， 启动 fail-fast</li>
 * </ul>
 * <p>
 * <b>安全注意</b>：
 * <ul>
 *     <li>日志中禁止输出 token 和密钥，本类不提供 toString 或日志打印 token 的方法</li>
 *     <li>token 放在 HTTP Header 中，受 HTTP/2 或 nginx 的 header 大小 限制 （通常 8KB）。
 *         permission 列表过长时（超过 100 个权限点）可能超出限制，需要评估是否改为
 *         短 token + 权限查询接口的组合</li>
 *     <li>access token 短期有效，续期用 refresh token （由mall-auth 管理）</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/13
 */
public class JwtTokenProvider {

    /**
     * 密钥最小长度：HS256 要求至少 32字节
     */
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final String issuer;
    private final Duration ttl;
    private final Clock clock;

    /**
     * 生产环境使用的构造器，使用系统 UTC 时钟
     */
    public JwtTokenProvider(JwtProperties properties) {
        this(properties, Clock.systemUTC());
    }

    /**
     * 测试使用的构造器，可注入固定时钟难过期逻辑
     */
    public JwtTokenProvider(JwtProperties properties, Clock clock) {
        String secret = properties.getJwtSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("mall.auth.jwt-secret must not be blank");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "mall.auth.jwt-secret must be at least " + MIN_SECRET_BYTES
                            + " bytes for HMAC signing, got " + secretBytes.length);
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.issuer = properties.getJwtIssuer();
        this.ttl = Duration.ofMinutes(properties.getJwtExpirationMinutes());
        this.clock = clock;
    }

    // ==================== 签发 ====================

    /**
     * 签发后台管理员 token。
     * claims 包含 userId、userName、userType=ADMIN、permissions。
     *
     * @param adminId     管理员ID,来自  t_admin_user.id
     * @param username    登录名
     * @param permissions ABAC 权限点集合，如 [“product:CREATE", "product:VIEW"]
     */
    public String generateAdminToken(Long adminId, String username,
                                     List<String> permissions) {
        return generate(adminId, username,
                AuthConstants.USER_TYPE_ADMIN,
                permissions == null ? List.of() : permissions);
    }

    /**
     * 统一的签发逻辑。
     * userId 和 userName 允许为 null？不允许——校验在调用方保证，
     * 此处不重复校验，避免每次签发都有分支判断。
     */
    private String generate(Long userId, String userName, String userType,
                            List<String> permissions) {
        Instant now = Instant.now(clock);
        Instant expiry = now.plus(ttl);

        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .claims(Map.of(
                        AuthConstants.CLAIM_USER_ID, userId,
                        AuthConstants.CLAIM_USER_NAME, userName,
                        AuthConstants.CLAIM_USER_TYPE, userType,
                        AuthConstants.CLAIM_PERMISSIONS, permissions))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(key)
                .compact();
    }

    // ==================== 验签 ====================

    /**
     * 验签并解析 claims。
     * <p>
     * 以下情况抛 {@link io.jsonwebtoken.JwtException}（或其子类）：
     * <ul>
     *   <li>签名无效：{@code SignatureException}</li>
     *   <li>token 过期：{@code ExpiredJwtException}</li>
     *   <li>issuer 不匹配：{@code IncorrectClaimException}</li>
     *   <li>token 格式错误：{@code MalformedJwtException}</li>
     * </ul>
     * 调用方负责 catch JwtException 并清空 SecurityContext。
     * <p>
     * 本方法不校验 {@code userType}。调用方（如 JwtAuthenticationFilter）
     * 需要根据自己是管理员 BFF 还是 C 端 BFF，额外校验 userType 的值。
     * 这样 design 是为了让 BffAdmin 和 BffCustomer 共用同一个验签器，
     * 各自做 userType 的过滤。
     *
     * @param token 原始 JWT 字符串，不含 "Bearer " 前缀
     */
    public Claims verify(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 claims 中提取 userId。userId 在签发时是 Long 类型，
     * 但 JSON 反序列化后可能是 Integer 或 Long，需要统一转换。
     * <p>
     * 如果 userId 为 null 或不是数字类型，抛 IllegalArgumentException。
     */
    public static Long extractUserId(Claims claims) {
        Object raw = claims.get(AuthConstants.CLAIM_USER_ID);
        if (raw == null) {
            throw new IllegalArgumentException("token missing userId claim");
        }
        if (raw instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalArgumentException(
                "userId claim is not a number: " + raw.getClass().getName());
    }

    /**
     * 从 claims 中提取权限点集合。
     * 如果 claims 中没有 permissions 字段，返回空列表。
     */
    public static List<String> extractPermissions(Claims claims) {
        Object raw = claims.get(AuthConstants.CLAIM_PERMISSIONS);
        if (raw == null) {
            return List.of();
        }
        if (raw instanceof List<?> list) {
            return list.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return List.of();
    }

    /**
     * token 有效期秒数，供 LoginResponse 的 expiresIn 使用
     */
    public long getExpiresInSeconds() {
        return ttl.toSeconds();
    }
}
