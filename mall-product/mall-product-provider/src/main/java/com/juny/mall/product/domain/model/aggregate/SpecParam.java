package com.juny.mall.product.domain.model.aggregate;


import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.SpecValueType;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;

import java.math.BigDecimal;
import java.util.Set;

/**
 * 规格参数（SpecTemplate 聚合内实体）。
 * <b>构造与变更方法包级私有</b>——只能经 SpecTemplate 聚合根操作。
 * <p>
 * Created by jun.Y on 2026/12/29
 */
public class SpecParam {

    private final SpecParamId paramId;
    private String paramName;
    private final boolean isSpec;
    private boolean isRequired;
    private boolean isSearchable;
    private final SpecValueType valueType;
    private Set<String> options;
    private Integer sort;

    SpecParam(SpecParamId paramId, String paramName, boolean isSpec,
              boolean isRequired, boolean isSearchable, SpecValueType valueType,
              Set<String> options, int sort) {
        this.paramId = paramId;
        this.paramName = paramName;
        this.isSpec = isSpec;
        this.isRequired = isRequired;
        this.isSearchable = isSearchable;
        this.valueType = valueType;
        this.options = options == null ? Set.of() : Set.copyOf(options);
        this.sort = sort;
    }

    /**
     * 持久化重建：infrastructure 可调
     */
    public static SpecParam reconstitute(SpecParamId paramId, String paramName, boolean isSpec,
                                         boolean isRequired, boolean isSearchable, SpecValueType valueType,
                                         Set<String> options, Integer sort) {
        return new SpecParam(paramId, paramName, isSpec, isRequired,
                isSearchable, valueType, options, sort);
    }

    void update(String paramName, Boolean isRequired, Boolean isSearchable,
                Set<String> options, Integer sort) {
        if (paramName != null) {
            if (paramName.isBlank()) {
                throw new ProductDomainException(
                        ProductDomainError.PARAM_INVALID, "paramName is blank");
            }
            this.paramName = paramName;
        }
        if (isRequired != null) this.isRequired = isRequired;
        if (isSearchable != null) this.isSearchable = isSearchable;
        if (options != null) {
            if (valueType == SpecValueType.ENUM && options.isEmpty()) {
                throw new ProductDomainException(
                        ProductDomainError.SPEC_PARAM_OPTIONS_REQUIRED);
            }
            this.options = Set.copyOf(options);
        }
        if (sort != null) this.sort = sort;
    }

    /**
     * 校验单个值是否符合本参数定义（类型 + 枚举范围）
     */
    public boolean validateValue(String value) {
        if (value == null || value.isBlank()) return false;
        return switch (valueType) {
            case NUMBER -> {
                try {
                    new BigDecimal(value);
                    yield true;
                } catch (NumberFormatException e) {
                    yield false;
                }
            }
            case ENUM -> options.contains(value);
            case TEXT -> true;
        };
    }

    public SpecParamId getParamId() {
        return paramId;
    }

    public String getParamName() {
        return paramName;
    }

    public boolean isSpec() {
        return isSpec;
    }

    public boolean isRequired() {
        return isRequired;
    }

    public boolean isSearchable() {
        return isSearchable;
    }

    public SpecValueType getValueType() {
        return valueType;
    }

    public Set<String> getOptions() {
        return options;
    }

    public Integer getSort() {
        return sort;
    }
}
