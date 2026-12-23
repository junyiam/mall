package com.juny.mall.product.infrastructure.config;


import com.juny.mall.product.infrastructure.id.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Configuration
public class IdGeneratorConfig {

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator(
            @Value("${mall.id.worker-id:0}") long workerId) {
        return new SnowflakeIdGenerator(workerId);
    }
}
