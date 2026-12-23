package com.juny.mall.inventory.provider.infrastructure.config;


import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.comm.id.WorkerIdResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 库存中心 ID 生成器配置，workerId 基数 600 （600~699)
 * <p>
 * Created by jun.Y on 2026/12/18
 */
@Configuration
public class IdGeneratorConfig {

    private static final long BASE_WORKER_ID = 600L;

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator() {
        return new SnowflakeIdGenerator(WorkerIdResolver.resolve(BASE_WORKER_ID));
    }

    @Bean
    public IdentifierGenerator identifierGenerator(SnowflakeIdGenerator snowflake) {
        return new IdentifierGenerator() {
            @Override
            public Number nextId(Object entity) {
                return snowflake.nextId();
            }

            @Override
            public String nextUUID(Object entity) {
                return Long.toString(snowflake.nextId());
            }
        };
    }
}
