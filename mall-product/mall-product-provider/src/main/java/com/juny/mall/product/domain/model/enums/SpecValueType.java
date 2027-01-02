package com.juny.mall.product.domain.model.enums;

import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;

/**
 * 规格参数取值类型（领域枚举）。零外部依赖。
 * <p>
 * Created by jun.Y on 2027/1/2
 */
public enum SpecValueType {
    TEXT, NUMBER, ENUM;

    /**
     * 从字符串解析（持久化重建粗重）；非法值抛 {@code SPEC_PARAM_INVLID}。
     */
    public static SpecValueType fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new ProductDomainException(ProductDomainError.SPEC_PARAM_INVALID,
                    "valueType is blank");
        }
        for (SpecValueType t : values()) {
            if (t.name().equals(name)) return t;
        }
        throw ProductDomainException.of(ProductDomainError.SPEC_PARAM_INVALID,
                "valueType=%s is invalid", name);
    }
}
