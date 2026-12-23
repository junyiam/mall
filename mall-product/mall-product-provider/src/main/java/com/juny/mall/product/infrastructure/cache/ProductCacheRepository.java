package com.juny.mall.product.infrastructure.cache;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Repository
@RequiredArgsConstructor
public class ProductCacheRepository {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private static final Duration TTL = Duration.ofMinutes(30);

    public Optional<ProductDetailResponse> get(Long productId) {
        String json = redis.opsForValue().get(key(productId));
        if (json == null) return Optional.empty();
        try {
            return Optional.of(objectMapper.readValue(json, ProductDetailResponse.class));
        } catch (JsonProcessingException e) {
            redis.delete(key(productId));
            return Optional.empty();
        }
    }

    public void put(Long productId, ProductDetailResponse detail) {
        try {
            redis.opsForValue().set(key(productId), objectMapper.writeValueAsString(detail), TTL);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cache serialization failed", e);
        }
    }

    public void evict(Long productId) {
        redis.delete(key(productId));
    }

    private String key(Long productId) {
        return "product:detail:" + productId;
    }
}
