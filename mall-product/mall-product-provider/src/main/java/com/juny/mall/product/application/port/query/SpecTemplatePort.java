package com.juny.mall.product.application.port.query;


import com.juny.mall.product.domain.model.aggregate.SpecTemplate;
import com.juny.mall.product.domain.model.valueobject.CategoryId;

/**
 * 规格模板加载端口：返回聚合根，用于商品创建/更新的模板校验。
 * <p>
 * Created by jun.Y on 2026/12/27
 */
public interface SpecTemplatePort {
    SpecTemplate getByCategoryId(CategoryId categoryId);
}
