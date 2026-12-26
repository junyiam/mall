package com.juny.mall.bff.admin.client;


import com.juny.mall.bff.admin.security.CurrentUserResolver;
import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.BrandApi;
import com.juny.mall.product.api.dto.request.ListBrandsRequest;
import com.juny.mall.product.api.dto.response.BrandNodeResponse;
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
 * 品牌 Dubbo 客户端——包装 {@link BrandApi} 并承担 BFF 侧防腐/异常翻译。
 * <p>
 * 品牌列表是读操作：{@code retries = 1}；与 {@link CategoryApiClient} 同一模式。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BrandApiClient {

    @DubboReference(version = "1.0.0", timeout = 1000, retries = 1,
            check = false)
    private BrandApi brandApi;

    private final CurrentUserResolver currentUserResolver;

    /**
     * 查询品牌列表（不分页）。
     *
     * @param includeDisabled 是否包含禁用品牌
     */
    public List<BrandNodeResponse> listBrands(boolean includeDisabled) {
        return invokeWithContext("listBrands",
                () -> brandApi.listBrands(new ListBrandsRequest(includeDisabled)));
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

            // Dubbo 3.x：消费端从 ServerContext 读取 Provider 回传的 attachment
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
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("product-service {} unexpected error", operation, e);
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    /**
     * 将下游回传的 String 错误码包装为 BFF 异常可识别的 {@link ErrorCode}。
     */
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
