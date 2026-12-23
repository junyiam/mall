package com.juny.mall.comm.jwt;


import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置属性。
 * 所有需要 JWT 的服务在 application.yaml 中配置 coermall.auth.* 即可。
 * 未配置 mall.auth.jwt-secret 的服务不会加载 {@code JwtTokenProvider},
 * 例如 Dubbo 的 mall-product-provider。
 * <p>
 * Created by jun.Y on 2026/12/16
 */
@ConfigurationProperties(prefix = "mall.auth")
public class JwtProperties {
    /**
     * HMAC 密钥，长度必须 >= 32 字节（HS256 最低要求）。
     * 密钥字节长度决定实际算法：
     *      32~47 字节 -> HS256
     *      48~63 字节 -> HS384
     *      64+ 字节 -> HS512
     */
    private String jwtSecret;

    /** 签发者标识。验签时强制校验，防止其他服务签发的 token 被误用 */
    private String jwtIssuer = "mall-auth";

    /** access token 有效期（分钟），默认 120 分钟 */
    private long jwtExpirationMinutes = 120;

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public String getJwtIssuer() {
        return jwtIssuer;
    }

    public void setJwtIssuer(String jwtIssuer) {
        this.jwtIssuer = jwtIssuer;
    }

    public long getJwtExpirationMinutes() {
        return jwtExpirationMinutes;
    }

    public void setJwtExpirationMinutes(long jwtExpirationMinutes) {
        this.jwtExpirationMinutes = jwtExpirationMinutes;
    }
}
