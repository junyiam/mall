package com.juny.mall.product.infrastructure.cache;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;
import com.juny.mall.product.application.port.CategoryQueryPort;
import com.juny.mall.product.infrastructure.persistence.mapper.CategoryMapper;
import com.juny.mall.product.infrastructure.persistence.po.CategoryPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 类目查询端口实现——Caffeine 本地缓存 + 数据库回源。
 * <p>
 * <b>缓存策略</b>：
 * <ul>
 *   <li>{@code childrenCache}：按 {@code parentId} 缓存该父类目下的子列表——
 *       容量 5000，TTL 10 分钟。缓存存全量数据（含禁用），
 *       查询时按 {@code includeDisabled} 过滤，避免缓存两份</li>
 *   <li>{@code categoryCache}：按 {@code categoryId} 缓存单条 PO——
 *       给 {@code getById} 校验用</li>
 * </ul>
 * <b>排序</b>：由 SQL 的 {@code ORDER BY sort DESC, id ASC} 完成——
 * 走 {@code idx_parent_status_sort(parent_id, status, sort)} 索引，
 * 不需要内存排序。
 * <b>缓存失效</b>：类目变更时由 {@code CategoryAdminAppService} 调用
 * {@link #evict} / {@link #evictAll} 主动失效。
 * <p>
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CategoryQueryPortImpl implements CategoryQueryPort {

    private final CategoryMapper categoryMapper;


    /**
     * 按 parentId 缓存了子类目列表（含禁用）
     */
    private final Cache<Long, List<CategoryNodeResponse>> childrenCache =
            Caffeine.newBuilder()
                    .maximumSize(5000)
                    .expireAfterWrite(Duration.ofMinutes(10))
                    .build();

    /**
     * 按 categoryId 缓存的单条 PO（getById 用）
     */
    private final Cache<Long, CategoryDTO> categoryCache = Caffeine.newBuilder()
            .maximumSize(5000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    @Override
    public CategoryDTO getById(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryCache.get(categoryId, this::loadCategoryFromDb);
    }

    @Override
    public List<CategoryNodeResponse> listByParentId(Long parentId, boolean includeDisabled) {
        if (parentId == null) {
            return null;
        }
        List<CategoryNodeResponse> all = childrenCache.get(parentId, this::loadChildrenFromDb);
        if (includeDisabled) {
            return all;
        }
        // 过滤禁用类目——缓存中存了命题，查询时按需过滤
        return all.stream()
                .filter(n -> n.status() != null && n.status() == 1)
                .toList();
    }

    private CategoryDTO loadCategoryFromDb(Long categoryId) {
        CategoryPO po = categoryMapper.selectById(categoryId);
        if (po == null || po.getStatus() == 0) {
            return null;
        }
        return new CategoryDTO(po.getId(), po.getPath(), po.getName());
    }

    private List<CategoryNodeResponse> loadChildrenFromDb(Long parentId) {
        List<CategoryPO> pos = categoryMapper.selectList(
                Wrappers.<CategoryPO>lambdaQuery()
                        .eq(CategoryPO::getParentId, parentId)
                        .orderByDesc(CategoryPO::getSort)
                        .orderByAsc(CategoryPO::getId));
        if (pos.isEmpty()) {
            return List.of();
        }
        return pos.stream().map(this::toResponse).toList();
    }

    private CategoryNodeResponse toResponse(CategoryPO po) {
        return new CategoryNodeResponse(
                po.getId(),
                po.getParentId(),
                po.getName(),
                po.getLevel(),
                po.getPath(),
                po.getIcon(),
                po.getSort(),
                po.getStatus());
    }

    /**
     * 失效单个父类目下的子列表缓存和单条类目缓存。
     * 供 {@code CategoryAdminAppService} 在类目 CRUD 后调用。
     */
    public void evict(Long parentId, Long categoryId) {
        if (parentId != null) {
            childrenCache.invalidate(parentId);
        }
        if (categoryId != null) {
            categoryCache.invalidate(categoryId);
        }
    }

    public void evictAll() {
        childrenCache.invalidateAll();
        categoryCache.invalidateAll();
        log.info("category cache evicted all");
    }

}
