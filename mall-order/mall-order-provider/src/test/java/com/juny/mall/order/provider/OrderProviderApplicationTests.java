package com.juny.mall.order.provider;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        // 上下文冒烟测试不依赖 Nacos / RocketMQ，避免本地未启动中间件时构建失败
        "spring.autoconfigure.exclude="
                + "org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration,"
                + "org.apache.rocketmq.spring.autoconfigure.RocketMQAutoConfiguration"
})
class OrderProviderApplicationTests {

    @Test
    void contextLoads() {
    }

}
