package com.juny.mall.product.infrastructure.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.domain.model.aggregate.Product;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;

/**
 * Product 聚合本地缓存组件（infrastructure 层内部）
 * <p><b>由谁使用</b>：
 * <ul>
 *     <li>{@code ProductRepositoryImpl}——{@link #getAggregate} 读回源缓存</li>
 *     <li>{@code ProductCachePortImpl}——{@link #evict}/{@link #evictAll} 失效</li>
 * </ul>
 * <p><b>为什么不暴露独立 LoadPort</b>；缓存是 Repository实现的策略细节
 * 跨聚合加载通过 Repository 自动走缓存，调用方无感知。
 * <p><b>缓存 Optional</b>：空结果（productId 不存在）也被缓存，防止空穿透；
 * TTL 10 分钟，创建后缓存自动过期。
 * <p>
 * Created by jun.Y on 2027/1/1
 */
@Component
public class ProductCache {

    private final Cache<Long, Optional<Product>> aggregateCache = Caffeine.newBuilder()
            .maximumSize(5000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    /**
     * 读回源：命中返回缓存，未命中调 loader 并写入缓存。
     * <p>{@code Optional.empty()} 非 null，也会被缓存（防止空结果穿透）。
     */
    public Optional<Product> getAggregate(Long productId,
                                          Function<Long, Optional<Product>> loader) {
        return aggregateCache.get(productId, loader::apply);
    }

    public void evict(Long productId) {
        if (productId != null) {
            aggregateCache.invalidate(productId);
        }
    }

    public void evictAll() {
        aggregateCache.invalidateAll();
    }
}
