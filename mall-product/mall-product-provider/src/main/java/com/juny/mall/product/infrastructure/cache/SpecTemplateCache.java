package com.juny.mall.product.infrastructure.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.domain.model.aggregate.SpecTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;

/**
 * SpecTemplate 本地缓存组件（infrastructure 层内部）。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Component
public class SpecTemplateCache {

    private final Cache<Long, Optional<SpecTemplate>> cache = Caffeine.newBuilder()
            .maximumSize(2000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    /**
     * 读回源：命中返回缓存，未命中调 loader 并写入缓存。
     * <p>{@code Optional.empty() 非 null， 也会被缓存（防止空结果穿透）}。</p>
     */
    public Optional<SpecTemplate> get(Long categoryId,
                                      Function<Long, Optional<SpecTemplate>> loader) {
        return cache.get(categoryId, loader::apply);
    }

    public void evict(Long categoryId) {
        if (categoryId != null) {
            cache.invalidate(categoryId);
        }
    }

    public void evictAll() {
        cache.invalidateAll();
    }
}
