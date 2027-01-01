package com.juny.mall.product.application.facade;

import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.SpecApi;
import com.juny.mall.product.api.dto.request.CreateSpecGroupRequest;
import com.juny.mall.product.api.dto.request.CreateSpecParamRequest;
import com.juny.mall.product.api.dto.request.UpdateSpecGroupRequest;
import com.juny.mall.product.api.dto.request.UpdateSpecParamRequest;
import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.exception.ProductErrorMapping;
import com.juny.mall.product.application.service.SpecTemplateAdminAppService;
import com.juny.mall.product.application.service.SpecTemplateQueryAppService;
import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.slf4j.MDC;

import java.util.List;
import java.util.function.Supplier;

/**
 * 规格模板 Dubbo Facade。
 * <p><b>execute 模板</b>：统一异常转换——
 * <ul>
 *   <li>业务异常（BizException / SystemException）：原样抛</li>
 *   <li>领域异常（ProductDomainException）：调 {@code ProductErrorMapping.toApiCode}
 *       转 BizException，与 Api 层错误码对齐</li>
 *   <li>其它异常：视为未预期错误 → SystemException(PRODUCT_DB_ERROR)，保留原始异常链</li>
 * </ul>
 * <p><b>不 catch IllegalArgumentException</b>：VO 构造失败等 IAE 属于未预期错误，
 * 走 ERROR 日志暴露问题，避免被误判为用户参数错误。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Slf4j
@DubboService
@RequiredArgsConstructor
public class SpecApiFacade implements SpecApi {

    private final SpecTemplateAdminAppService adminService;
    private final SpecTemplateQueryAppService queryService;

    @Override
    public SpecGroupResponse createGroup(CreateSpecGroupRequest request) {
        requestNotNUll("createGroup", "request", request);
        requestNotNUll("createGroup", "categoryId", request.categoryId());
        return execute("createGroup", request.categoryId(),
                () -> adminService.createGroup(request));
    }

    @Override
    public SpecGroupResponse updateGroup(UpdateSpecGroupRequest request) {
        requestNotNUll("updateGroup", "request", request);
        requestNotNUll("updateGroup", "groupId", request.groupId());
        return execute("updateGroup", request.groupId(),
                () -> adminService.updateGroup(request));
    }

    @Override
    public void deleteGroup(Long groupId) {
        requestNotNUll("deleteGroup", "groupId", groupId);
        execute("deleteGroup", groupId, () -> {
            adminService.deleteGroup(groupId);
            return null;
        });
    }

    @Override
    public List<SpecGroupResponse> listGroups(Long categoryId) {
        requestNotNUll("listGroups", "categoryId", categoryId);
        return execute("listGroups", categoryId, () -> queryService.listGroups(categoryId));
    }

    @Override
    public SpecGroupResponse getGroup(Long groupId) {
        requestNotNUll("getGroup", "groupId", groupId);
        return execute("getGroup", groupId, () -> queryService.getGroupById(groupId));
    }

    @Override
    public SpecParamResponse createParam(CreateSpecParamRequest request) {
        requestNotNUll("createParam", "request", request);
        requestNotNUll("createParam", "groupId", request.groupId());
        return execute("createParam", request.groupId(),
                () -> adminService.createParam(request));
    }

    @Override
    public SpecParamResponse updateParam(UpdateSpecParamRequest request) {
        requestNotNUll("updateParam", "request", request);
        requestNotNUll("updateParam", "paramId", request.paramId());
        return execute("updateParam", request.paramId(),
                () -> adminService.updateParam(request));
    }

    @Override
    public void deleteParam(Long paramId) {
        requestNotNUll("deleteParam", "paramId", paramId);
        execute("deleteParam", paramId, () -> {
            adminService.deleteParam(paramId);
            return null;
        });
    }

    @Override
    public List<SpecParamResponse> listParams(Long groupId) {
        requestNotNUll("listParams", "groupId", groupId);
        return execute("listParams", groupId, () -> queryService.listParams(groupId));
    }

    @Override
    public SpecParamResponse getParam(Long paramId) {
        requestNotNUll("getParam", "paramId", paramId);
        return execute("getParam", paramId, () -> queryService.getParamById(paramId));
    }

    // ==================== 聚合读 ====================

    @Override
    public List<SpecParamResponse> listAllParamsByCategory(Long categoryId, Boolean isSpec, Boolean isSearchable) {
        requestNotNUll("listAllParamsByCategory", "categoryId", categoryId);
        requestNotNUll("listAllParamsByCategory", "isSpec", isSpec);
        requestNotNUll("listAllParamsByCategory", "isSearchable", isSearchable);
        return execute("listAllParamsByCategory", categoryId,
                () -> queryService.listAllParamsByCategory(categoryId, isSpec, isSearchable));
    }

    // ==================== 契约防护 ====================

    /**
     * 契约防护：参数为 null 时打 WARN 日志并抛 {@code BizException(PRODUCT_PARAM_INVALID)}。
     * <p><b>日志只记录定位所需最少信息</b>：operation + field + traceId。
     * 不记录 request 完整对象（防 PII 泄露、防日志膨胀）、不记录字段值（为 null 无信息）、
     * 不记录堆栈（4xx 是业务预期，非编程错误）。
     * <p><b>为什么在 Facade 层打</b>：provider 侧自观测——不依赖调用方（BFF）日志；
     * 直连 Dubbo 的调用方未必记录。
     */
    private void requestNotNUll(String operation, String field, Object value) {
        if (value == null) {
            log.warn("param validation failed, operation={}, field={} is null, traceId={}",
                    operation, field, AuthConstants.MDC_TRACE_ID);
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID);
        }
    }

    // ==================== 统一执行模板 ====================

    /**
     * 统一异常处理模板。
     * <ul>
     *   <li>{@code BizException} / {@code SystemException}：原样抛</li>
     *   <li>{@code ProductDomainException}：领域层只抛错误码 + {@code String.format} detail，
     *       此处统一 {@code log.warn} + 映射为 {@code BizException}</li>
     *   <li>其它 {@code Exception}（含 {@code IllegalStateException}）：{@code log.error}
     *       带堆栈，转 {@code SystemException(PRODUCT_DB_ERROR)}</li>
     * </ul>
     */
    private <T> T execute(String operation, Object bizKey, Supplier<T> action) {
        try {
            return action.get();
        } catch (BizException | SystemException e) {
            throw e;
        } catch (ProductDomainException e) {
            log.warn("domain exception, operation={}, bizKey={}, error={}, detail={}, traceId={}",
                    operation, bizKey, e.getError(), e.getMessage(), AuthConstants.MDC_TRACE_ID);
            throw new BizException(ProductErrorMapping.toApiCode(e.getError()));
        } catch (Exception e) {
            // 编程错误（IllegalStateException 等）/ 未预期异常；ERROR + 堆栈，统一转系统错误
            log.error("unexpected exception in {}, bizKey={}, traceId={}",
                    operation, bizKey, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            throw new SystemException(ProductErrorCode.PRODUCT_DB_ERROR, e);
        }
    }

}
