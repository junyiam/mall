package com.juny.mall.product.infrastructure.persistence.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.product.domain.model.aggregate.SpecGroup;
import com.juny.mall.product.domain.model.aggregate.SpecParam;
import com.juny.mall.product.domain.model.enums.SpecValueType;
import com.juny.mall.product.domain.model.valueobject.SpecGroupId;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;
import com.juny.mall.product.infrastructure.persistence.po.SpecGroupPO;
import com.juny.mall.product.infrastructure.persistence.po.SpecParamPO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * SpecTemplate 聚合 PO <-> 领域转换。
 * <p>
 * toGroupPO / toParamPO 不设置 createdAt/updatedAt——由 MetaObjectHandler
 * 填充（INSERT 填 createdAt， INSERT_UPDATE 填 updatedAt）；updateById 时
 * createdAt 为 null 不被 更新，天然保留原值。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Component
public class SpecTemplatePoConverter {

    private static final TypeReference<Set<String>> OPTIONS_TYPE = new TypeReference<>() {};
    private final ObjectMapper objectMapper;

    public SpecTemplatePoConverter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SpecGroup toGroupDomain(SpecGroupPO po, List<SpecParamPO> paramPOs) {
        var params = paramPOs.stream().map(this::toParamDomain).toList();
        return SpecGroup.reconstitute(
                SpecGroupId.of(po.getId()), po.getGroupName(),
                po.getSort() == null ? 0 : po.getSort(), params);
    }

    public SpecParam toParamDomain(SpecParamPO po) {
        return SpecParam.reconstitute(
                SpecParamId.of(po.getId()), po.getParamName(),
                po.getIsSpec() == 1, po.getIsRequired() == 1,
                po.getIsSearchable() == 1,
                SpecValueType.fromName(po.getValueType()),
                parseOptions(po.getOptions()),
                po.getSort() == null ? 0 : po.getSort());
    }

    public SpecGroupPO toGroupPO(SpecGroup group, Long categoryId) {
        SpecGroupPO po = new SpecGroupPO();
        po.setId(group.getGroupId().value());
        po.setCategoryId(categoryId);
        po.setGroupName(group.getGroupName());
        po.setSort(group.getSort());
        return po;
    }

    public SpecParamPO toParamPO(SpecParam param, Long groupId, Long categoryId) {
        SpecParamPO po = new SpecParamPO();
        po.setId(param.getParamId().value());
        po.setGroupId(groupId);
        po.setCategoryId(categoryId);
        po.setParamName(param.getParamName());
        po.setIsSpec(param.isSpec() ? 1 : 0);
        po.setIsRequired(param.isRequired() ? 1 : 0);
        po.setIsSearchable(param.isSearchable() ? 1 : 0);
        po.setValueType(param.getValueType().name());
        po.setOptions(writeOptions(param.getOptions()));
        po.setSort(param.getSort());
        return po;
    }

    private Set<String> parseOptions(String json) {
        if (json == null || json.isBlank()) return Set.of();
        try {
            return objectMapper.readValue(json, OPTIONS_TYPE);
        } catch (JsonProcessingException e) {
            return Set.of();
        }
    }

    private String writeOptions(Set<String> options) {
        if (options == null || options.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("serialize spec options failed", e);
        }
    }
}
