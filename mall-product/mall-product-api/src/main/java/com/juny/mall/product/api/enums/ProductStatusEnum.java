package com.juny.mall.product.api.enums;

/**
 * 商品状态。值一旦发布永久固定，只能追加不能修改。
 * 与 product-service 内部的 ProductStatus 领域枚举分离，由 Facade 负责转换。
 * Created by jun.Y on 2026/12/10
 */
public enum ProductStatusEnum {

    DRAFT("草稿"),
    ON_SHELF("在售"),
    OFF_SHELF("已下架"),
    DELETED("已删除");

    private final String description;

    ProductStatusEnum(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}