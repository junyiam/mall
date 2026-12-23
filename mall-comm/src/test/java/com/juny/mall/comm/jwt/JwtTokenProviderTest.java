package com.juny.mall.comm.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JWT 签发与验签单元测试（mall-comm 公共实现）。
 * Created by jun.Y on 2026/12/13
 */
class JwtTokenProviderTest {

    private static final String SECRET = "unit-test-secret-must-be-at-least-32-bytes-long!!";

    @Test
    void generateEmbedsAdminClaimsAndExpectedTtl() {
        JwtProperties properties = new JwtProperties();
        properties.setJwtSecret(SECRET);
        properties.setJwtIssuer("mall-auth");
        properties.setJwtExpirationMinutes(120);
        JwtTokenProvider provider = new JwtTokenProvider(properties);
        List<String> permissions = List.of("product:CREATE", "product:VIEW");

        String token = provider.generateAdminToken(1L, "admin", permissions);

        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("mall-auth", claims.getIssuer());
        assertEquals("1", claims.getSubject());
        assertEquals(1L, ((Number) claims.get("userId")).longValue());
        assertEquals("admin", claims.get("userName", String.class));
        assertEquals("ADMIN", claims.get("userType", String.class));
        assertEquals(permissions, claims.get("permissions", List.class));
        assertEquals(7200L, provider.getExpiresInSeconds());
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }
}
