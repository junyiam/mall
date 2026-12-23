package com.juny.mall.comm.autoconfigure;

import com.juny.mall.comm.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JwtAutoConfiguration 条件装配测试。
 * 覆盖：无密钥不装配、有密钥即装配（同一 provider 同时支持签发与验签）。
 * Created by jun.Y on 2026/12/15
 */
class JwtAutoConfigurationTest {

    private static final String SECRET = "auto-config-secret-must-be-at-least-32-bytes!!";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JwtAutoConfiguration.class));

    @Test
    void noSecretMeansNoJwtBeans() {
        // 模拟 product-provider：未声明 mall.auth.jwt-secret
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(JwtTokenProvider.class);
        });
    }

    @Test
    void secretCreatesProviderForSigningAndVerification() {
        // auth 签发侧与 bff 验签侧都只需配置相同密钥
        runner.withPropertyValues(
                        "mall.auth.jwt-secret=" + SECRET,
                        "mall.auth.jwt-issuer=mall-auth",
                        "mall.auth.jwt-expiration-minutes=60")
                .run(context -> {
                    assertThat(context).hasSingleBean(JwtTokenProvider.class);
                    assertThat(context.getBean(JwtTokenProvider.class).getExpiresInSeconds())
                            .isEqualTo(3600L);
                });
    }
}
