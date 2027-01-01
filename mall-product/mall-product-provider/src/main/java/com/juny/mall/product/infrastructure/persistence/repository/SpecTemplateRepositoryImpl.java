package com.juny.mall.product.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.aggregate.SpecGroup;
import com.juny.mall.product.domain.model.aggregate.SpecParam;
import com.juny.mall.product.domain.model.aggregate.SpecTemplate;
import com.juny.mall.product.domain.model.valueobject.CategoryId;
import com.juny.mall.product.domain.repository.SpecTemplateRepository;
import com.juny.mall.product.infrastructure.cache.SpecTemplateCache;
import com.juny.mall.product.infrastructure.persistence.converter.SpecTemplatePoConverter;
import com.juny.mall.product.infrastructure.persistence.mapper.SpecGroupMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SpecParamMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SpecTemplateMapper;
import com.juny.mall.product.infrastructure.persistence.po.SpecGroupPO;
import com.juny.mall.product.infrastructure.persistence.po.SpecParamPO;
import com.juny.mall.product.infrastructure.persistence.po.SpecTemplatePO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 规格模板聚合仓储实现。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class SpecTemplateRepositoryImpl implements SpecTemplateRepository {

    private final SpecTemplateMapper templateMapper;
    private final SpecGroupMapper groupMapper;
    private final SpecParamMapper paramMapper;
    private final SpecTemplatePoConverter converter;
    private final SpecTemplateCache cache;

    // ==================== 读（走缓存） ====================

    @Override
    public Optional<SpecTemplate> findByCategoryId(CategoryId categoryId) {
        Long cid = categoryId.value();
        return cache.get(cid, id -> loadFromDb(CategoryId.of(id)));
    }

    private Optional<SpecTemplate> loadFromDb(CategoryId categoryId) {
        Long cid = categoryId.value();
        SpecTemplatePO mainPo = templateMapper.selectById(cid);
        if (mainPo == null) {
            return Optional.empty();
        }

        List<SpecGroupPO> groupPOs = groupMapper.selectList(
                Wrappers.<SpecGroupPO>lambdaQuery()
                        .eq(SpecGroupPO::getCategoryId, cid)
                        .orderByDesc(SpecGroupPO::getSort)
                        .orderByAsc(SpecGroupPO::getId));

        List<Long> groupIds = groupPOs.stream().map(SpecGroupPO::getId).toList();
        List<SpecParamPO> paramPOs = paramMapper.selectList(
                Wrappers.<SpecParamPO>lambdaQuery()
                        .in(SpecParamPO::getGroupId, groupIds)
                        .orderByDesc(SpecParamPO::getSort)
                        .orderByAsc(SpecParamPO::getId));
        Map<Long, List<SpecParamPO>> paramsByGroup = paramPOs.stream()
                .collect(Collectors.groupingBy(SpecParamPO::getGroupId));
        List<SpecGroup> groups = groupPOs.stream()
                .map(gpo -> converter.toGroupDomain(gpo,
                        paramsByGroup.getOrDefault(gpo.getId(), List.of())))
                .toList();

        return Optional.of(SpecTemplate.reconstitute(categoryId, groups,
                mainPo.getVersion() == null ? 0 : mainPo.getVersion()));
    }


    @Override
    public void save(SpecTemplate template) {
        Long categoryId = template.getCategoryId().value();
        if (template.getVersion() != 0) {
            throw new IllegalStateException(
                    "save requires version == 0, got " + template.getVersion()
                            + ", categoryId=" + categoryId
                            + "; use update() for existing template");
        }
        SpecTemplatePO po = new SpecTemplatePO();
        po.setCategoryId(categoryId);

        try {
            templateMapper.insert(po);
        } catch (DuplicateKeyException e) {
            // 并发首次配置：另一个请求已 insert
            throw new ProductDomainException(
                    ProductDomainError.SPEC_TEMPLATE_CONCURRENT_MODIFIED,
                    "concurrent insert template, categoryId=" + categoryId);
        }
        syncGroupsAndParams(template, categoryId);
        log.info("spec template saved, categoryId={}, version={}, groupCount={}",
                categoryId, template.getVersion(), template.getGroups().size());
    }

    /**
     * update (CAS 更新)
     */
    @Override
    public void update(SpecTemplate template) {
        Long categoryId = template.getCategoryId().value();
        SpecTemplatePO toUpdate = new SpecTemplatePO();
        toUpdate.setCategoryId(categoryId);
        int rows = templateMapper.updateById(toUpdate);
        if (rows == 0) {
            SpecTemplatePO current = templateMapper.selectById(categoryId);
            if (current == null) {
                throw new IllegalStateException("template not found during update, categoryId=" + categoryId);
            }
            throw new ProductDomainException(
                    ProductDomainError.SPEC_TEMPLATE_CONCURRENT_MODIFIED,
                    "categoryId=" + categoryId + ", expectedVersion=" + template.getVersion()
                            + ", currentVersion=" + current.getVersion());
        }
        template.incrementVersion(); // @Version 只回填 PO，需手动同步领域对象
        syncGroupsAndParams(template, categoryId);
        log.info("spec template updated, categoryId={}, version={}, groupCount={}",
                categoryId, template.getVersion(), template.getGroups().size());
    }

    // =========================子表增量同步====================

    /**
     * 子表增量同步：删除已移除组/参数， upsert 变更，唯一索引冲突兜底转领域异常
     */
    private void syncGroupsAndParams(SpecTemplate template, Long categoryId) {
        List<SpecGroupPO> existingGroupPOs = groupMapper.selectList(
                Wrappers.<SpecGroupPO>lambdaQuery()
                        .eq(SpecGroupPO::getCategoryId, categoryId));
        Map<Long, SpecGroupPO> existingGroupMap = existingGroupPOs.stream().
                collect(Collectors.toMap(SpecGroupPO::getId, g -> g));

        Set<Long> domainGroupIds = template.getGroups().stream()
                .map(g -> g.getGroupId().value())
                .collect(Collectors.toSet());

        List<Long> removedGroupIds = existingGroupPOs.stream()
                .map(SpecGroupPO::getId)
                .filter(id -> !domainGroupIds.contains(id))
                .toList();
        if (!removedGroupIds.isEmpty()) {
            paramMapper.delete(Wrappers.<SpecParamPO>lambdaQuery()
                    .in(SpecParamPO::getGroupId, removedGroupIds));
            groupMapper.deleteBatchIds(removedGroupIds);
        }

        for (SpecGroup group : template.getGroups()) {
            Long groupId = group.getGroupId().value();
            SpecGroupPO existing = existingGroupMap.get(groupId);
            try {
                if (existing == null) {
                    groupMapper.insert(converter.toGroupPO(group, categoryId));
                } else if (!Objects.equals(existing.getGroupName(), group.getGroupName())
                        || !Objects.equals(existing.getSort(), group.getSort())) {
                    existing.setGroupName(group.getGroupName());
                    existing.setSort(group.getSort());
                    groupMapper.updateById(existing);
                }
            } catch (DuplicateKeyException e) {
                throw new ProductDomainException(
                        ProductDomainError.SPEC_GROUP_NAME_DUPLICATE,
                        "duplication group name, categoryId=" + categoryId
                                + ", groupName=" + group.getGroupName());
            }
            syncParams(group, categoryId);
        }

    }

    private void syncParams(SpecGroup group, Long categoryId) {
        Long groupId = group.getGroupId().value();
        List<SpecParamPO> existingParamPOs = paramMapper.selectList(
                Wrappers.<SpecParamPO>lambdaQuery()
                        .eq(SpecParamPO::getGroupId, groupId));
        Map<Long, SpecParamPO> existingMap = existingParamPOs.stream()
                .collect(Collectors.toMap(SpecParamPO::getId, p -> p));

        Set<Long> domainParamIds = group.getParams().stream()
                .map(p -> p.getParamId().value())
                .collect(Collectors.toSet());

        List<Long> removeIds = existingParamPOs.stream()
                .map(SpecParamPO::getId)
                .filter(id -> !domainParamIds.contains(id))
                .toList();
        if (!removeIds.isEmpty()) {
            paramMapper.deleteBatchIds(removeIds);
        }

        for (SpecParam param : group.getParams()) {
            Long paramId = param.getParamId().value();
            SpecParamPO existing = existingMap.get(paramId);
            try {
                if (existing == null) {
                    paramMapper.insert(converter.toParamPO(param, groupId, categoryId));
                } else {
                    paramMapper.updateById(converter.toParamPO(param, groupId, categoryId));
                }
            } catch (DuplicateKeyException e) {
                throw new ProductDomainException(
                        ProductDomainError.SPEC_PARAM_NAME_DUPLICATE,
                        "duplicate param name, groupId=" + groupId
                                + ", paramName=" + param.getParamName());
            }
        }
    }

}
