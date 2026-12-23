package com.juny.mall.product;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@SpringBootApplication(scanBasePackages = "com.juny.mall.product")
@MapperScan("com.juny.mall.product.infrastructure.persistence.mapper")
@EnableDubbo
@EnableTransactionManagement
public class ProductProviderApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductProviderApplication.class);
    }
}
