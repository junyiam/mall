package com.juny.mall.user.infrastructure.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码编码器配置。
 * UserProfileAppService 修改/校验密码依赖 PasswordEncoder，
 * spring-security-crypto 只提供实现类，不会自动注册 bean。
 * Created by jun.Y on 2026/12/16
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // 与 mall-auth 保持一致：strength 12
        return new BCryptPasswordEncoder(12);
    }
}
