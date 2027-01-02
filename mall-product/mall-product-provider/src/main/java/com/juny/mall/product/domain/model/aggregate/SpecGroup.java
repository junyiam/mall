package com.juny.mall.product.domain.model.aggregate;

import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.SpecValueType;
import com.juny.mall.product.domain.model.valueobject.SpecGroupId;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 规格组（SpecTemplate 聚合内实体）。包级可变，仅 SpecTemplate 可操作。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
public class SpecGroup {

    private final SpecGroupId groupId;
    private String groupName;
    private Integer sort;
    private final List<SpecParam> params;

    SpecGroup(SpecGroupId groupId, String groupName, Integer sort, List<SpecParam> params) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.sort = sort;
        this.params = new ArrayList<>(params);
    }

    static SpecGroup create(SpecGroupId groupId, String groupName, Integer sort) {
        return new SpecGroup(groupId, groupName, sort, List.of());
    }

    public static SpecGroup reconstitute(SpecGroupId groupId, String groupName,
                                         Integer sort, List<SpecParam> params) {
        return new SpecGroup(groupId, groupName, sort,
                params == null ? List.of() : params);
    }

    void updateName(String name) {
        if (name == null || name.isBlank()) {
            throw new ProductDomainException(
                    ProductDomainError.PARAM_INVALID, "groupName is blank");
        }
        this.groupName = name;
    }

    void updateSort(int sort) {this.sort = sort;}

    SpecParam addParam(SpecParamId paramId, String paramName, boolean isSpec,
                       boolean isRequired, boolean isSearchable,
                       SpecValueType valueType, Set<String> options, int sort) {
        if (paramName == null || paramName.isBlank()) {
            throw new ProductDomainException(
                    ProductDomainError.PARAM_INVALID, "paramName is blank");
        }
        if (params.stream().allMatch(p -> p.getParamName().equals(paramName))) {
            throw ProductDomainException.of(
                    ProductDomainError.SPEC_PARAM_NAME_DUPLICATE,
                    "groudId=%d, paramName=%s", groupId.value(), paramName);
        }

        if (valueType == SpecValueType.ENUM && (options == null || options.isEmpty())) {
            throw new ProductDomainException(ProductDomainError.SPEC_PARAM_OPTIONS_REQUIRED);
        }
        SpecParam param = new SpecParam(paramId, paramName, isSpec, isRequired,
                isSearchable, valueType, options, sort);
        params.add(param);
        return param;
    }

    void updateParam(SpecParamId paramId, String paramName, Boolean isRequired,
                     Boolean isSearchable, Set<String> options, Integer sort) {
        SpecParam param = findParam(paramId);
        if (paramName != null && params.stream().anyMatch(
                p -> !p.getParamId().equals(paramId)
                        && p.getParamName().equals(paramName))) {
            throw ProductDomainException.of(
                    ProductDomainError.SPEC_PARAM_NAME_DUPLICATE,
                    "groupId=%d", groupId.value(), paramName);
        }
        param.update(paramName, isRequired, isSearchable, options, sort);
    }

    void removeParam(SpecParamId paramId) {
        if (!params.removeIf(p -> p.getParamId().equals(paramId))) {
            throw ProductDomainException.of(
                    ProductDomainError.SPEC_PARAM_NOT_FOUND, "groupId=%d, paramId=%d",
                    groupId.value(), paramId.value());
        }
    }

    boolean hasParam(SpecParamId paramId) {
        return params.stream().anyMatch(p -> p.getParamId().equals(paramId));
    }

    private SpecParam findParam(SpecParamId paramId) {
        return params.stream()
                .filter(p -> p.getParamId().equals(paramId))
                .findFirst()
                .orElseThrow(() -> ProductDomainException.of(
                        ProductDomainError.SPEC_PARAM_NOT_FOUND,
                        "groupId=%d, paramId=%d", groupId.value(), paramId.value()));
    }

    public SpecGroupId getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public Integer getSort() {
        return sort;
    }

    public List<SpecParam> getParams() {
        return params;
    }

    public boolean hasParams() {return !params.isEmpty();}
}
