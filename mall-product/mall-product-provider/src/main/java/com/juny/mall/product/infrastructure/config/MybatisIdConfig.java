package com.juny.mall.product.infrastructure.config;


import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.juny.mall.product.infrastructure.id.SnowflakeIdGenerator;
import org.springframework.context.annotation.Configuration;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Configuration
public class MybatisIdConfig {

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
