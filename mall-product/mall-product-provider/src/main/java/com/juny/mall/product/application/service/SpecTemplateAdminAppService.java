package com.juny.mall.product.application.service;

import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.product.api.dto.request.CreateSpecGroupRequest;
import com.juny.mall.product.api.dto.request.CreateSpecParamRequest;
import com.juny.mall.product.api.dto.request.UpdateSpecGroupRequest;
import com.juny.mall.product.api.dto.request.UpdateSpecParamRequest;
import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.api.enums.SpecValueTypeEnum;
import com.juny.mall.product.application.assembler.SpecTemplateAssembler;
import com.juny.mall.product.application.port.cache.SpecTemplateCachePort;
import com.juny.mall.product.application.port.query.SpecTemplateQueryPort;
import com.juny.mall.product.application.support.AfterCommitExecutor;
import com.juny.mall.product.domain.model.aggregate.SpecGroup;
import com.juny.mall.product.domain.model.aggregate.SpecParam;
import com.juny.mall.product.domain.model.aggregate.SpecTemplate;
import com.juny.mall.product.domain.model.enums.SpecValueType;
import com.juny.mall.product.domain.model.valueobject.CategoryId;
import com.juny.mall.product.domain.model.valueobject.SpecGroupId;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;
import com.juny.mall.product.domain.repository.SpecTemplateRepository;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 规格模板管理用例（写操作）。
 * <p><b>写路径</b>：加载聚合 → 调用聚合方法（业务规则在聚合根内校验）→
 * <b>save（新建）/ update（更新）显式分流</b> → afterCommit 缓存失效。
 * <p><b>领域异常不 catch</b>——传播到 {@code SpecApiFacade.execute} 统一映射。
 * <p><b>事务边界</b>在本类（{@code @Transactional}）；Repository 不标事务。
 * <p><b>版本同步归 Repository</b>：save 不递增内存 version（DB 也是 0）；update CAS
 * 成功后由 Repository 调 {@code template.incrementVersion()}。
 * <p><b>save/update 分流</b>：{@code createGroup} 是唯一可能「首次配置模板」的入口
 * （分类下尚无任何组时 SpecTemplate 主表不存在），需先 {@code findByCategoryId}
 * 判断 isNew；其余操作（updateGroup / deleteGroup / createParam / updateParam /
 * deleteParam）模板必然已存在，走 update。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpecTemplateAdminAppService {

    private final SpecTemplateRepository templateRepository;
    private final SpecTemplateQueryPort queryPort;
    private final SpecTemplateCachePort cachePort;
    private final SnowflakeIdGenerator idGen;
    private AfterCommitExecutor afterCommit;

    //======================== 规格组 ===========================

    @Transactional(rollbackFor = Exception.class)
    public SpecGroupResponse createGroup(CreateSpecGroupRequest request) {
        CategoryId categoryId = CategoryId.of(request.categoryId());
        Optional<SpecTemplate> existing = templateRepository.findByCategoryId(categoryId);
        boolean isNew = existing.isEmpty();
        SpecTemplate template = existing.orElseGet(() -> SpecTemplate.empty(categoryId));

        SpecGroup group = template.addGroup(
                SpecGroupId.of(idGen.nextId()),
                request.groupName(),
                request.sort() == null ? 0 : request.sort());
        persistAndEvict(template, isNew, categoryId.value());

        log.info("spec group created, categoryId={}, groupId={}, groupName={}",
                categoryId.value(), group.getGroupId().value(), group.getGroupName());
        return new SpecGroupResponse(
                group.getGroupId().value(),
                categoryId.value(),
                group.getGroupName(),
                group.getSort());
    }

    @Transactional(rollbackFor = Exception.class)
    public SpecGroupResponse updateGroup(UpdateSpecGroupRequest request) {
        Long categoryIdValue = requireCategoryByGroupId(request.groupId());
        CategoryId categoryId = CategoryId.of(categoryIdValue);
        SpecTemplate template = load(categoryId);

        template.updateGroup(SpecGroupId.of(request.groupId()),
                request.groupName(), request.sort());
        persistAndEvict(template, false, categoryIdValue);

        SpecGroupResponse response = queryPort.getGroupById(request.groupId());
        if (response == null) {
            throw new BizException(ProductErrorCode.SPEC_GROUP_NOT_FOUND);
        }
        log.info("spec group updated, categoryId={}, groupId={}",
                categoryIdValue, request.groupId());
        return response;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteGroup(Long groupId) {
        Long categoryIdValue = requireCategoryByGroupId(groupId);
        CategoryId categoryId = CategoryId.of(categoryIdValue);
        SpecTemplate template = load(categoryId);

        template.removeGroup(SpecGroupId.of(groupId));
        persistAndEvict(template, false, categoryIdValue);

        log.info("spec group deleted, categoryId={}, groupId={}",
                categoryIdValue, groupId);
    }

    //======================== 规格参数 ===========================

    @Transactional(rollbackFor = Exception.class)
    public SpecParamResponse createParam(CreateSpecParamRequest request) {
        Long categoryIdValue = requireCategoryByGroupId(request.groupId());
        CategoryId categoryId = CategoryId.of(categoryIdValue);
        // 组存在说明模板已保存，模板必然存在，走 update
        SpecTemplate template = load(categoryId);

        SpecValueType valueType = toDomainValueType(request.valueType());
        SpecParam param = template.addParam(
                SpecGroupId.of(request.groupId()),
                SpecParamId.of(idGen.nextId()),
                request.paramName(),
                request.isSpec(),
                request.isRequired(),
                request.isSearchable(),
                valueType,
                request.options(),
                request.sort() == null ? 0 : request.sort());
        persistAndEvict(template, false, categoryIdValue);

        log.info("spec param created, categoryId={}, groupId={}, paramId={}, paramName={}",
                categoryIdValue, request.groupId(),
                param.getParamId(), param.getParamName());
        return SpecTemplateAssembler.INSTANCE.toParamResponse(
                param, request.groupId(), categoryIdValue);
    }

    @Transactional(rollbackFor = Exception.class)
    public SpecParamResponse updateParam(UpdateSpecParamRequest request) {
        Long categoryIdValue = requireCategoryByParamId(request.paramId());
        CategoryId categoryId = CategoryId.of(categoryIdValue);
        SpecTemplate template = load(categoryId);

        template.updateParam(SpecParamId.of(request.paramId()),
                request.paramName(),
                request.isRequired(),
                request.isSearchable(),
                request.options(),
                request.sort());
        persistAndEvict(template, false, categoryIdValue);

        SpecParamResponse response = queryPort.getParamById(request.paramId());
        if (response == null) {
            throw new BizException(ProductErrorCode.SPEC_PARAM_NOT_FOUND);
        }
        log.info("spec param updated, categoryId={}, paramId={}",
                categoryIdValue, request.paramId());
        return response;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteParam(Long paramId) {
        Long categoryIdValue = requireCategoryByParamId(paramId);
        CategoryId categoryId = CategoryId.of(categoryIdValue);
        SpecTemplate template = load(categoryId);

        template.removeParam(SpecParamId.of(paramId));
        persistAndEvict(template, false, categoryIdValue);

        log.info("spec param deleted, categoryId={}, paramId={}",
                categoryIdValue, paramId);
    }


    // ==================== 内部辅助 ====================

    /**
     * 显式分流 save / update，再 afterCommit 失效缓存。
     * <p>{@code isNew} 由调用方根据 {@code findByCategoryId().isEmpty()} 传入——
     * 不在 Repository 内部猜，避免「并发首次配置」被误判为 update。
     */
    private void persistAndEvict(SpecTemplate template, boolean isNew, Long categoryIdValue) {
        if (isNew) {
            templateRepository.save(template);
        } else {
            templateRepository.update(template);
        }
        afterCommit.execute(() -> cachePort.evict(categoryIdValue));
    }

    /**
     * 加载模板；不存在抛 {@code BizException(SPEC_GROUP_NOT_FOUND)}。
     * <p>调用方已通过 {@code requireCategoryByGroupId}/{@code requireCategoryByParamId}
     * 确认组/参数存在（隐含模板存在），加载失败属数据不一致，统一按「规格组不存在」返回。
     */
    private SpecTemplate load(CategoryId categoryId) {
        return templateRepository.findByCategoryId(categoryId)
                .orElseThrow(() -> new BizException(ProductErrorCode.SPEC_GROUP_NOT_FOUND));
    }


    /**
     * 按 groupId 反查 categoryId；组不存在抛 {@code BizException(SPEC_GROUP_NOT_FOUND)}
     */
    private Long requireCategoryByGroupId(@NotNull Long groupId) {
        Long categoryId = queryPort.findCategoryIdByGroupId(groupId);
        if (categoryId == null) {
            throw new BizException(ProductErrorCode.SPEC_GROUP_NOT_FOUND);
        }
        return categoryId;
    }

    /**
     * 按 paramId 反查 categoryId；参数不存在抛 {@code BizException(SPEC_PARAM_NOT_FOUND)}
     */
    private Long requireCategoryByParamId(Long paramId) {
        Long categoryId = queryPort.findCategoryIdByParamId(paramId);
        if (categoryId == null) {
            throw new BizException(ProductErrorCode.SPEC_PARAM_NOT_FOUND);
        }
        return categoryId;
    }

    /**
     * API 枚举 → 领域枚举
     */
    private SpecValueType toDomainValueType(SpecValueTypeEnum apiType) {
        return switch (apiType) {
            case TEXT -> SpecValueType.TEXT;
            case NUMBER -> SpecValueType.NUMBER;
            case ENUM -> SpecValueType.ENUM;
        };
    }

    private void saveAndEvict(SpecTemplate template) {
        templateRepository.save(template);
        Long categoryIdValue = template.getCategoryId().value();
        afterCommit.execute(() -> cachePort.evict(categoryIdValue));
    }
}
