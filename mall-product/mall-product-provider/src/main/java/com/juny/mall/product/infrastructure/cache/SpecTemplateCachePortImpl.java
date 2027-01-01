package com.juny.mall.product.infrastructure.cache;

import com.juny.mall.product.application.port.cache.SpecTemplateCachePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 缓存失效商品实现：委托（@link SpecTemplateCache）。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Component
@RequiredArgsConstructor
public class SpecTemplateCachePortImpl implements SpecTemplateCachePort {

    private final SpecTemplateCache cache;

    @Override
    public void evict(Long categoryId) {
        cache.evict(categoryId);
    }

    @Override
    public void evictAll() {
        cache.evictAll();
    }
}
