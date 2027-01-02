package com.juny.mall.product.infrastructure.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * 商品详情 L1 本地缓存（Caffeine，TTL 5min）。
 * <p>
 * {@link ProductDetailCachePortImpl} 读写它、{@link ProductDetailEvictListener}
 * 广播失效它——共享同一实例。
 *
 * <b>TTL 5min</b>——短 TTL 兜底一致性：即使广播丢失，本地缓存最多 5 分钟自动过期。
 * <p>
 * Created by jun.Y on 2027/1/2
 */
@Component
public class ProductDetailLocalCache {

    private final Cache<Long, ProductDetailResponse> cache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofMinutes(5))
            .build();

    public Optional<ProductDetailResponse> get(Long productId) {
        return Optional.ofNullable(cache.getIfPresent(productId));
    }

    public void put(Long productId, ProductDetailResponse detail) {
        cache.put(productId, detail);
    }

    public void evict(Long productId) {
        if (productId != null) {
            cache.invalidate(productId);
        }
    }
}
