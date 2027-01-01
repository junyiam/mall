package com.juny.mall.product.domain.model.enums;


import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;

/**
 * 规格参数取值类型（领域枚举）。零外部依赖。
 * <p>
 * Created by jun.Y on 2026/12/28
 */
public enum SpecValueType {
    TEXT, NUMBER, ENUM;

    public static SpecValueType fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new ProductDomainException(
                    ProductDomainError.SPEC_PARAM_INVALID, "valueType 不能为空");
        }

        for (SpecValueType t : values()) {
            if (t.name().equals(name)) return t;
        }
        throw new ProductDomainException(
                ProductDomainError.SPEC_PARAM_INVALID, "valueType 不合法：" + name);
    }
}
