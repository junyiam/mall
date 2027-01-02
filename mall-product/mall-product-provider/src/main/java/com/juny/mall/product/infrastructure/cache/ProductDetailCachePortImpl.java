package com.juny.mall.product.infrastructure.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.application.port.cache.ProductDetailCachePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * 商品详情两级缓存端口实现：Caffeine L1 + Redis L2 + 广播失效。
 * <p>
 * Created by jun.Y on 2027/1/2
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductDetailCachePortImpl implements ProductDetailCachePort {

    private static final Duration REDIS_TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final ProductDetailLocalCache localCache;

    @Override
    public Optional<ProductDetailResponse> get(Long productId) {
        return localCache.get(productId)
                .or(() -> getFromRedis(productId));
    }

    /**
     * L2 Redis 回源。命中则回填 L1；反序列化失败删除脏 key 并返回 empty。
     */
    private Optional<ProductDetailResponse> getFromRedis(Long productId) {
        String key = ProductCacheKeys.detail(productId);
        String json = redis.opsForValue().get(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            ProductDetailResponse detail = objectMapper.readValue(json, ProductDetailResponse.class);
            localCache.put(productId, detail);
            return Optional.of(detail);
        } catch (JsonProcessingException e) {
            log.warn("detail cache deserialize failed, evict. productId={}",
                    productId, e);
            redis.delete(key);
            return Optional.empty();
        }
    }

    @Override
    public void put(Long productId, ProductDetailResponse detail) {
        localCache.put(productId, detail);
        try {
            redis.opsForValue().set(ProductCacheKeys.detail(productId),
                    objectMapper.writeValueAsString(detail), REDIS_TTL);
        } catch (JsonProcessingException e) {
            log.warn("detail cache serialize failed. productId={}",
                    productId, e);
        }
    }

    @Override
    public void evict(Long productId) {
        localCache.evict(productId);
        redis.delete(ProductCacheKeys.detail(productId));
        redis.convertAndSend(ProductCacheKeys.DETAIL_EVICT_CHANNEL,
                String.valueOf(productId));
    }
}
