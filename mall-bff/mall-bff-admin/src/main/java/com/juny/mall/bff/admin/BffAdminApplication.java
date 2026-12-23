package com.juny.mall.bff.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * 排除 UserDetailsServiceAutoConfiguration：本服务走无状态 JWT，不使用 Spring Security
 * 默认的内存用户（避免启动时打印随机密码）。待 JWT 认证链落地、提供自定义
 * UserDetailsService/AuthenticationProvider 后，此排除可移除。
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class BffAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(BffAdminApplication.class, args);
    }

}
