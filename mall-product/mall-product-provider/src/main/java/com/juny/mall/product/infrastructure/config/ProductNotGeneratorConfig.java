package com.juny.mall.product.infrastructure.config;


import com.juny.mall.product.infrastructure.id.ProductNoGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Configuration
public class ProductNotGeneratorConfig {

    @Bean
    public ProductNoGenerator productNoGenerator() {
        return new ProductNoGenerator();
    }
}
