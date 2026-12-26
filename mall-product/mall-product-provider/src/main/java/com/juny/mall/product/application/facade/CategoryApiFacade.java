package com.juny.mall.product.application.facade;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.CategoryApi;
import com.juny.mall.product.api.dto.request.ListCategoriesRequest;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.service.CategoryQueryAppService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.slf4j.MDC;

import java.util.List;
import java.util.function.Supplier;

/**
 * 类目 Dubbo 门面实现。
 * <p>
 * 薄门面——只面请求判空、委派应用服务、异常翻译。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@DubboService(version = "1.0.0")
@RequiredArgsConstructor
public class CategoryApiFacade implements CategoryApi {

    private final CategoryQueryAppService categoryQueryService;

    @Override
    public List<CategoryNodeResponse> listCategories(ListCategoriesRequest request) {
        requiredRequest(request, "listCategories");
        return execute("listCategories", request.parentId(),
                () -> categoryQueryService.listCategories(request));
    }

    private <T> T execute(String operation, Object bizKey, Supplier<T> action) {
        try {
            return action.get();
        } catch (BizException | SystemException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            log.warn("illegal argument in {}, bizKey={}, msg={}",
                    operation, bizKey, e.getMessage());
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID);
        } catch (Exception e) {
            // 最后一个参数传 Throwable，SLF4J 才会打印完整堆栈；SystemException 保留 cause
            log.error("unexpected exception in {}, bizKey={}, traceId={}",
                    operation, bizKey, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            throw new SystemException(ProductErrorCode.PRODUCT_DB_ERROR, e);
        }
    }

    private void requiredRequest(Object request, String operation) {
        if (request == null) {
            log.warn("null request in {}", operation);
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID);
        }
    }
}
