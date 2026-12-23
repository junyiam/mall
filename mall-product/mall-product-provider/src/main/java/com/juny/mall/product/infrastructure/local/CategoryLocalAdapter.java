package com.juny.mall.product.infrastructure.local;


import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.application.port.CategoryPort;
import com.juny.mall.product.infrastructure.persistence.mapper.CategoryMapper;
import com.juny.mall.product.infrastructure.persistence.po.CategoryPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Component
@RequiredArgsConstructor
public class CategoryLocalAdapter implements CategoryPort {

    private final CategoryMapper categoryMapper;

    /**
     * 类目变更频率极低，本地缓存 10 分钟，容量 5000 足够覆盖全部类目
     */
    private final Cache<Long, CategoryDTO> cache = Caffeine.newBuilder()
            .maximumSize(5000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    @Override
    public CategoryDTO getById(Long categoryId) {
        return cache.get(categoryId, this::loadFromDb);
    }

    private CategoryDTO loadFromDb(Long categoryId) {
        CategoryPO po = categoryMapper.selectById(categoryId);
        if (po == null || po.getStatus() == 0) {
            return null;
        }
        return new CategoryDTO(po.getId(), po.getPath(), po.getName());
    }

    /**
     * 类目变更后由后台管理端调用，主动失效缓存
     * @param categoryId
     */
    public void evict(Long categoryId) {
        cache.invalidate(categoryId);
    }

    public void evictAll() {
        cache.invalidateAll();
    }
}
