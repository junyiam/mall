package com.juny.mall.product.application.assembler;

import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;
import com.juny.mall.product.api.enums.SpecValueTypeEnum;
import com.juny.mall.product.domain.model.aggregate.SpecGroup;
import com.juny.mall.product.domain.model.aggregate.SpecParam;
import com.juny.mall.product.domain.model.enums.SpecValueType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

/**
 *
 * Created by jun.Y on 2026/12/31
 */
@Mapper
public interface SpecTemplateAssembler {

    SpecTemplateAssembler INSTANCE = Mappers.getMapper(SpecTemplateAssembler.class);

    /**
     * {@link SpecGroup} → {@link SpecGroupResponse}。
     * <p>{@code categoryId} 由调用方传入——{@link SpecGroup} 是聚合内实体，
     * 不自带 categoryId（categoryId 在聚合根 {@code SpecTemplate} 上）。
     *
     * @param group      规格组领域实体（非 null）
     * @param categoryId 所属分类 ID（非 null）
     */
    default SpecGroupResponse toGroupResponse(SpecGroup group, Long categoryId) {
        return new SpecGroupResponse(
                group.getGroupId().value(),
                categoryId,
                group.getGroupName(),
                group.getSort());
    }

    /**
     * {@link SpecParam} → {@link SpecParamResponse}。
     * <p>{@code groupId} 与 {@code categoryId} 由调用方传入——{@link SpecParam}
     * 是聚合内实体，不自带这两个字段（groupId 在 SpecGroup 上，categoryId 在
     * 聚合根 SpecTemplate 上）。
     *
     * @param param      规格参数领域实体（非 null）
     * @param groupId    所属规格组 ID（非 null）
     * @param categoryId 所属分类 ID（非 null）
     */
    default SpecParamResponse toParamResponse(SpecParam param,
                                              Long groupId, Long categoryId) {
        return new SpecParamResponse(
                param.getParamId().value(),
                groupId,
                categoryId,
                param.getParamName(),
                param.isSpec(),
                param.isRequired(),
                param.isSearchable(),
                toApiValueType(param.getValueType()),
                param.getOptions(),
                param.getSort());
    }

    /**
     * 领域枚举 {@link SpecValueType} → API 枚举 {@link SpecValueTypeEnum}。
     * <p>{@code switch} 无 {@code default}——新增 {@link SpecValueType} 枚举值
     * 未映射时编译失败，强制覆盖（CLAUDE.md §13）。
     */
    @Named("toApiValueType")
    default SpecValueTypeEnum toApiValueType(SpecValueType type) {
        return switch (type) {
            case TEXT -> SpecValueTypeEnum.TEXT;
            case NUMBER -> SpecValueTypeEnum.NUMBER;
            case ENUM -> SpecValueTypeEnum.ENUM;
        };
    }
}