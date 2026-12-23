package com.juny.mall.inventory.provider;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@SpringBootApplication(scanBasePackages = "com.juny.mall.inventory.provider")
@MapperScan("com.juny.mall.inventory.provider.infrastructure.persistence.mapper")
@EnableDubbo
@EnableTransactionManagement
public class InventoryProviderApplication {
    public static void main(String[] args) {
        SpringApplication.run(InventoryProviderApplication.class);
    }
}
