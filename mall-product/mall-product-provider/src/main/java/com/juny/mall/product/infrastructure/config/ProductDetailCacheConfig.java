package com.juny.mall.product.infrastructure.config;

import com.juny.mall.product.infrastructure.cache.ProductCacheKeys;
import com.juny.mall.product.infrastructure.cache.ProductDetailEvictListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 *
 * Created by jun.Y on 2027/1/2
 */
@Configuration
public class ProductDetailCacheConfig {

    @Bean
    public RedisMessageListenerContainer productDetailCacheListenerContainer(
            RedisConnectionFactory connectionFactory,
            ProductDetailEvictListener listener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listener,
                new ChannelTopic(ProductCacheKeys.DETAIL_EVICT_CHANNEL));
        return container;
    }
}
