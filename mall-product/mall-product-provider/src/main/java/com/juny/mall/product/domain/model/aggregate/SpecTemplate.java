package com.juny.mall.product.domain.model.aggregate;


import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.SpecValueType;
import com.juny.mall.product.domain.model.valueobject.CategoryId;
import com.juny.mall.product.domain.model.valueobject.SpecGroupId;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 分类规格模板聚合根。
 * <p><b>聚合根身份</b>：{@link CategoryId}</p>。
 * <b>聚合内实体</b>：{@link SpecGroup} → {@link SpecParam}。
 * <p><b>乐观锁</b>：{@code version}（主表 t_spec_template 承载）。仓储 save 时
 * CAS 校验，冲突抛 {@link ProductDomainError#SPEC_TEMPLATE_CONCURRENT_MODIFIED}。
 * <p><b>跨聚合</b>：{@code Product.categoryId} 引用本聚合 categoryId；商品创建/更新
 * 时通过 {@code SpecTemplatePort} 加载模板，调 {@link #validateAttrs} /
 * {@link #validateSkuSpecs}。
 * <p>
 * created by jun.y on 2026/12/29
 */
public class SpecTemplate {

    private final CategoryId categoryId;
    private final List<SpecGroup> groups;
    private int version;

    private SpecTemplate(CategoryId categoryId, List<SpecGroup> groups, int version) {
        this.categoryId = categoryId;
        this.groups = new ArrayList<>(groups);
        this.version = version;
    }

    public static SpecTemplate empty(CategoryId categoryId) {
        if (categoryId == null) {
            throw new ProductDomainException(
                    ProductDomainError.PARAM_INVALID, "分类ID不能为空");
        }
        return new SpecTemplate(categoryId, List.of(), 0);
    }

    public static SpecTemplate reconstitute(CategoryId categoryId,
                                            List<SpecGroup> groups, int version) {
        return new SpecTemplate(categoryId,
                groups == null ? List.of() : groups, version);
    }


    // ==================== 规格组操作 ====================

    public SpecGroup addGroup(SpecGroupId groupId, String groupName, int sort) {
        if (groupName == null || groupName.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "groupName is blank");
        }
        if (groups.stream().anyMatch(g -> g.getGroupName().equals(groupName))) {
            throw ProductDomainException.of(ProductDomainError.SPEC_GROUP_NAME_DUPLICATE,
                    "categoryId=%d, groupName=%s", categoryId.value(), groupName);
        }
        SpecGroup group = SpecGroup.create(groupId, groupName, sort);
        groups.add(group);
        return group;
    }

    public void updateGroup(SpecGroupId groupId, String groupName, Integer sort) {
        SpecGroup group = requireGroup(groupId);
        if (groupName != null) {
            if (groups.stream().anyMatch(
                    g -> !g.getGroupId().equals(groupId)
                            && g.getGroupName().equals(groupName))) {
                throw ProductDomainException.of(ProductDomainError.SPEC_GROUP_NAME_DUPLICATE,
                        "categoryId=%d, groupName=%s", categoryId.value(), groupName);
            }
            group.updateName(groupName);
        }
        if (sort != null) group.updateSort(sort);
    }

    public void removeGroup(SpecGroupId groupId) {
        SpecGroup group = requireGroup(groupId);
        if (group.hasParams()) {
            throw ProductDomainException.of(ProductDomainError.SPEC_GROUP_NOT_EMPTY,
                    "categoryId=%d, groupId=%d", categoryId.value(), groupId.value());
        }
        groups.remove(group);
    }


    // ==================== 规格参数操作 ====================

    public SpecParam addParam(SpecGroupId groupId, SpecParamId paramId,
                              String paramName, boolean isSpec, boolean isRequired,
                              boolean isSearchable, SpecValueType valueType,
                              Set<String> options, int sort) {
        SpecGroup group = requireGroup(groupId);
        return group.addParam(paramId, paramName, isSpec, isRequired,
                isSearchable, valueType, options, sort);
    }

    public void updateParam(SpecParamId paramId, String paramName, Boolean isRequired,
                            Boolean isSearchable, Set<String> options, Integer sort) {
        SpecGroup group = requireGroupByParamId(paramId);
        group.updateParam(paramId, paramName, isRequired, isSearchable, options, sort);
    }

    public void removeParam(SpecParamId paramId) {
        SpecGroup group = requireGroupByParamId(paramId);
        group.removeParam(paramId);
    }

    // ==================== 模板校验（商品侧调用） ====================

    public List<SpecParam> attrParams() {
        return groups.stream()
                .flatMap(g -> g.getParams().stream())
                .filter(p -> !p.isSpec())
                .toList();
    }

    public List<SpecParam> specParams() {
        return groups.stream()
                .flatMap(g -> g.getParams().stream())
                .filter(SpecParam::isSpec)
                .toList();
    }

    /**
     * 校验 SPU 商品参数（attrs）：不允许未声明参数；必填必须存在且非空；值符合类型/枚举。
     * 空模板时：attrs 为空放行，非空一律拒绝。
     */
    public void validateAttrs(Map<SpecParamId, String> attrs) {
        List<SpecParam> attrParams = attrParams();
        Set<SpecParamId> declaredIds = attrParams.stream()
                .map(SpecParam::getParamId)
                .collect(Collectors.toSet());

        if (attrs != null) {
            for (SpecParamId paramId : attrs.keySet()) {
                if (!declaredIds.contains(paramId)) {
                    throw new ProductDomainException(
                            ProductDomainError.SPEC_PARAM_INVALID,
                            "参数 " + paramId.value() + " 不在该分类的模板中");
                }
            }
        }
        for (SpecParam p : attrParams) {
            String v = attrs == null ? null : attrs.get(p.getParamId());
            if (p.isRequired() && (v == null || v.isBlank())) {
                throw new ProductDomainException(
                        ProductDomainError.SPEC_PARAM_REQUIRED,
                        "必填参数缺失: " + p.getParamName());
            }
            if (v != null && !p.validateValue(v)) {
                throw new ProductDomainException(
                        ProductDomainError.SPEC_VALUE_INVALID,
                        "参数 " + p.getParamName() + " 的值不合法: " + v);
            }
        }
    }

    /**
     * 校验单个 SKU 的规格组合：规格项齐全、值合法、不允许非规格参数。
     */
    public void validateSkuSpecs(Map<SpecParamId, String> specValues) {
        List<SpecParam> specs = specParams();
        Set<SpecParamId> declaredSpecIds = specs.stream()
                .map(SpecParam::getParamId)
                .collect(Collectors.toSet());

        if (specValues != null) {
            for (SpecParamId paramId : specValues.keySet()) {
                if (!declaredSpecIds.contains(paramId)) {
                    throw new ProductDomainException(
                            ProductDomainError.SPEC_PARAM_INVALID,
                            "参数 " + paramId.value() + " 不是规格项");
                }
            }
        }
        for (SpecParam p : specs) {
            String v = specValues == null ? null : specValues.get(p.getParamId());
            if (v == null || v.isBlank()) {
                throw new ProductDomainException(
                        ProductDomainError.SKU_SPEC_INCOMPLETE,
                        "SKU规格缺失: " + p.getParamName());
            }
            if (!p.validateValue(v)) {
                throw new ProductDomainException(
                        ProductDomainError.SPEC_VALUE_INVALID,
                        "规格 " + p.getParamName() + " 的值不合法: " + v);
            }
        }
    }

    /**
     * 乐观锁版本递增（save 成功且为更新时由仓储调用，规范 5.6）
     */
    public void incrementVersion() {this.version++;}

    // ==================== 内部辅助 ====================

    private SpecGroup requireGroup(SpecGroupId groupId) {
        return groups.stream()
                .filter(g -> g.getGroupId().equals(groupId))
                .findFirst()
                .orElseThrow(() -> new ProductDomainException(
                        ProductDomainError.SPEC_GROUP_NOT_FOUND,
                        "规格组不存在: " + groupId.value()));
    }

    private SpecGroup requireGroupByParamId(SpecParamId paramId) {
        return groups.stream()
                .filter(g -> g.hasParam(paramId))
                .findFirst()
                .orElseThrow(() -> new ProductDomainException(
                        ProductDomainError.SPEC_PARAM_NOT_FOUND,
                        "规格参数不存在: " + paramId.value()));
    }

    public CategoryId getCategoryId() {return categoryId;}

    public List<SpecGroup> getGroups() {return List.copyOf(groups);}

    public int getVersion() {return version;}

}
