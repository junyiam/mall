package com.juny.mall.product.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;
import com.juny.mall.product.api.enums.SpecValueTypeEnum;
import com.juny.mall.product.application.port.query.SpecTemplateQueryPort;
import com.juny.mall.product.domain.model.aggregate.SpecParam;
import com.juny.mall.product.infrastructure.persistence.mapper.SpecGroupMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SpecParamMapper;
import com.juny.mall.product.infrastructure.persistence.po.SpecGroupPO;
import com.juny.mall.product.infrastructure.persistence.po.SpecParamPO;
import com.juny.mall.product.infrastructure.persistence.po.SpecTemplatePO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

/**
 * 规格模板读模型查询端口实现。
 * <p><b>职责</b>：直接查 Mapper 转 DTO，不加载聚合根（ArchUnit
 * {@code query_port_returns_dto_not_aggregate} 强制）。
 * <p><b>SQL</b>：MyBatis-Plus 对 PO 的 {@code selectList}/{@code selectById} 生成
 * 显式列（非 {@code SELECT *}）；单字段投影用 {@code .select(...)} 进一步收敛。
 * <p><b>排序</b>：{@code sort} 越大越靠前 → {@code ORDER BY sort DESC}；
 * 同 sort 用 {@code ORDER BY id ASC} 保证稳定分页。
 * <p><b>JSON 字段</b>：{@code options} 存 JSON 数组，用 Spring 注入的
 * {@code ObjectMapper}（共享配置）解析；解析失败返回空 Set 并打 WARN（不阻断查询）。
 * <p><b>返回 null</b>：{@code getGroupById}/{@code getParamById}/反查 categoryId 在
 * 记录不存在时返回 null——由调用方（应用服务）决定是否抛 {@code BizException}。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class SpecTemplateQueryPortImpl implements SpecTemplateQueryPort {

    private static final TypeReference<Set<String>> OPTIONS_TYPE = new TypeReference<>() {};

    private final SpecGroupMapper groupMapper;
    private final SpecParamMapper paramMapper;
    private final ObjectMapper objectMapper;

    // ==================== 规格组读 ====================

    @Override
    public List<SpecGroupResponse> listGroups(Long categoryId) {
        List<SpecGroupPO> pos = groupMapper.selectList(
                Wrappers.<SpecGroupPO>lambdaQuery()
                        .eq(SpecGroupPO::getId, categoryId)
                        .orderByDesc(SpecGroupPO::getSort)
                        .orderByAsc(SpecGroupPO::getId));
        return pos.stream().map(this::toGroupResponse).toList();
    }

    @Override
    public SpecGroupResponse getGroupById(Long groupId) {
        SpecGroupPO po = groupMapper.selectById(groupId);
        return po == null ? null : toGroupResponse(po);
    }

    // ==================== 规格参数读 ====================

    @Override
    public List<SpecParamResponse> listParams(Long groupId) {
        List<SpecParamPO> pos = paramMapper.selectList(
                Wrappers.<SpecParamPO>lambdaQuery()
                        .eq(SpecParamPO::getGroupId, groupId)
                        .orderByDesc(SpecParamPO::getSort)
                        .orderByAsc(SpecParamPO::getId));
        return pos.stream().map(this::toParamResponse).toList();
    }


    @Override
    public SpecParamResponse getParamById(Long paramId) {
        SpecParamPO po = paramMapper.selectById(paramId);
        return po == null ? null : toParamResponse(po);
    }

    // ==================== 反查 categoryId（投影查询，只查单字段） ====================

    @Override
    public Long findCategoryIdByGroupId(Long groupId) {
        SpecGroupPO po = groupMapper.selectOne(
                Wrappers.<SpecGroupPO>lambdaQuery()
                        .select(SpecGroupPO::getCategoryId)
                        .eq(SpecGroupPO::getId, groupId));
        return po == null ? null : po.getCategoryId();
    }

    @Override
    public Long findCategoryIdByParamId(Long paramId) {
        SpecParamPO po = paramMapper.selectOne(
                Wrappers.<SpecParamPO>lambdaQuery()
                        .select(SpecParamPO::getCategoryId)
                        .eq(SpecParamPO::getId, paramId));
        return po == null ? null : po.getCategoryId();
    }

    // ==================== 按分类跨组查全部参数（可选过滤） ====================

    @Override
    public List<SpecParamResponse> listAllParamsByCategory(Long categoryId,
                                                           Boolean isSpec,
                                                           Boolean isSearchable) {
        LambdaQueryWrapper<SpecParamPO> query = Wrappers.<SpecParamPO>lambdaQuery()
                .eq(SpecParamPO::getCategoryId, categoryId);
        if (isSpec != null) {
            query.eq(SpecParamPO::getIsSpec, isSpec ? 1 : 0);
        }
        if (isSearchable != null) {
            query.eq(SpecParamPO::getIsSearchable, isSearchable ? 1 : 0);
        }
        List<SpecParamPO> pos = paramMapper.selectList(query);
        return pos.stream().map(this::toParamResponse).toList();
    }


    // ==================== PO → DTO ====================

    private SpecGroupResponse toGroupResponse(SpecGroupPO po) {
        return new SpecGroupResponse(
                po.getId(),
                po.getCategoryId(),
                po.getGroupName(),
                po.getSort() == null ? 0 : po.getSort());
    }

    private SpecParamResponse toParamResponse(SpecParamPO po) {
        return new SpecParamResponse(
                po.getId(),
                po.getGroupId(),
                po.getCategoryId(),
                po.getParamName(),
                po.getIsSpec() == 1,
                po.getIsRequired() == 1,
                po.getIsSearchable() == 1,
                SpecValueTypeEnum.valueOf(po.getValueType()),
                parseOptions(po.getId(), po.getOptions()),
                po.getSort() == null ? 0 : po.getSort());
    }

    /**
     * 解析 options JSON 数组。解析失败返回空 Set 并打 WARN（不阻断查询）。
     * <p>记 paramId 便于定位损坏行；{@code po.getOptions()} 已为 null/空时直接返回。
     */
    private Set<String> parseOptions(Long paramId, String json) {
        if (json == null || json.isBlank()) {
            return Set.of();
        }
        try {
            return objectMapper.readValue(json, OPTIONS_TYPE);
        } catch (JsonProcessingException e) {
            log.warn("parse spec options failed, paramId={}, raw={}",
                    paramId, json, e);
            return Set.of();
        }
    }
}
