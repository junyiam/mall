package com.juny.mall.inventory.provider.infrastructure.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 *
 * Created by jun.Y on 2026/12/19
 */
@Configuration
public class TimeConfig {

    /**
     * 全局统一时钟，显示指定业务时区
     * 避免依赖服务器默认，防止跨环境部署时的时间偏移
     */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Shanghai"));
    }
}
