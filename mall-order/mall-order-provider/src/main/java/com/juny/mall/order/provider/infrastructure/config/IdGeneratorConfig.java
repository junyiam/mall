package com.juny.mall.order.provider.infrastructure.config;


import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.comm.id.WorkerIdResolver;
import com.juny.mall.order.provider.infrastructure.id.OrderNoGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 订单服务 ID 配置。
 * workerId 基数 200（200~299）——与 product(100)、auth(300)、user(500)、inventory(600) 错开。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
@Configuration
public class IdGeneratorConfig {

    private static final long BASE_WORKER_ID = 200L;

    @Bean
    public SnowflakeIdGenerator snowflakeIdGenerator() {
        return new SnowflakeIdGenerator(WorkerIdResolver.resolve(BASE_WORKER_ID));
    }

    @Bean
    public OrderNoGenerator orderNoGenerator(SnowflakeIdGenerator snowflake) {
        // 订单号节点位复用 workerId % 100，与雪花保持一致的节点标识
        return new OrderNoGenerator(WorkerIdResolver.resolve(BASE_WORKER_ID));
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