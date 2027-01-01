package com.juny.mall.product.application.port;

/**
 *
 * Created by jun.Y on 2027/1/1
 */
public interface ProductCachePort {
    void evict(Long productId);
    void evictAll();
}
