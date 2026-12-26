package com.juny.mall.bff.admin.client;


import com.juny.mall.bff.admin.security.CurrentUserResolver;
import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.CategoryApi;
import com.juny.mall.product.api.dto.request.ListCategoriesRequest;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

/**
 * 类目 Dubbo 客户端 ——包装 CategoryApi。
 * <p>
 * 类目查询是读操作，允许一次重试——{@code retries = 1}
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CategoryApiClient {

    @DubboReference(version = "1.0.0", timeout = 1000, retries = 1,
            check = false)
    private CategoryApi categoryApi;

    private final CurrentUserResolver currentUserResolver;

    /**
     * 查询某父类目下的子类目列表。
     *
     * @param parentId        父类目ID，0 表示一级类目
     * @param includeDisabled 是否饮食禁用类目
     */
    public List<CategoryNodeResponse> listCategories(Long parentId,
                                                     boolean includeDisabled) {
        return invokeWithContext("listCategories",
                () -> categoryApi.listCategories(
                        new ListCategoriesRequest(parentId, includeDisabled)));
    }

    private <T> T invokeWithContext(String operation, Supplier<T> supplier) {
        try {
            RpcContext.getClientAttachment()
                    .setAttachment(AuthConstants.ATTACHMENT_OPERATOR_ID,
                            String.valueOf(currentUserResolver.getUserId()))
                    .setAttachment(AuthConstants.ATTACHMENT_OPERATOR_NAME,
                            currentUserResolver.getUserName());
            return supplier.get();
        } catch (RpcException e) {
            log.error("product-service {} failed, traceId={}", operation,
                    MDC.get(AuthConstants.MDC_TRACE_ID), e);

            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (remoteCode != null) {
                throw new BizException(new RemoteErrorCode(remoteCode,
                        e.getMessage() == null ? "下游业务处理失败" : e.getMessage()));
            }
            if (e.isTimeout()) {
                throw new SystemException(CommonErrorCode.RPC_TIMEOUT, e);
            }
            throw new SystemException(CommonErrorCode.SERVICE_UNAVAILABLE, e);
        } catch (Exception e) {
            log.error("product-service {} unexpected error", operation, e);
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    private record RemoteErrorCode(String code, String message) implements ErrorCode {
        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getMessage() {
            return message;
        }

        @Override
        public int getHttpStatus() {
            return 400;
        }

        @Override
        public LogLevel getLogLevel() {
            return LogLevel.WARN;
        }

        @Override
        public boolean isRetryable() {
            return false;
        }
    }
}
