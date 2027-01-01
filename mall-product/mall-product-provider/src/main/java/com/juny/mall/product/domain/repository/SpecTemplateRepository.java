package com.juny.mall.product.domain.repository;

import com.juny.mall.product.domain.model.aggregate.SpecTemplate;
import com.juny.mall.product.domain.model.valueobject.CategoryId;

import java.util.Optional;

/**
 * 规格模板聚合根仓储。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
public interface SpecTemplateRepository {

    Optional<SpecTemplate> findByCategoryId(CategoryId categoryId);

    void save(SpecTemplate template);

    void update(SpecTemplate template);
}
