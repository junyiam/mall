package com.juny.mall.user.infrastructure.config;


import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Configuration
public class IdGeneratorConfig {

    private static final long BASE_WORKER_ID = 500L;

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator() {
        return new SnowflakeIdGenerator(WorkerIdResolver.resolve(BASE_WORKER_ID));
    }

    @Bean
    public IdentifierGenerator identifierGenerator(SnowflakeIdGenerator snowflake) {
        return new IdentifierGenerator() {
            @Override public Number nextId(Object entity) { return snowflake.nextId(); }
            @Override public String nextUUID(Object entity) {
                return Long.toString(snowflake.nextId());
            }
        };
    }
}