package com.juny.mall.product.application.port.cache;

/**
 * 规格模板缓存失效端口（基础设施写副作用）。
 *
 * Created by jun.Y on 2026/12/31
 */
public interface SpecTemplateCachePort {
    void evict(Long categoryId);
    void evictAll();
}
