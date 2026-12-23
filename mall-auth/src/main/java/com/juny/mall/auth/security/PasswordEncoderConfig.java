package com.juny.mall.auth.security;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // strength 12: 单次哈希约 250ms, 平衡安全性与登录延迟
        return new BCryptPasswordEncoder(12);
    }
}
