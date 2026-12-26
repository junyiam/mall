package com.juny.mall.bff.admin.client;


import com.juny.mall.bff.admin.exception.BffErrorCode;
import com.juny.mall.bff.admin.security.CurrentUserResolver;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.ProductApi;
import com.juny.mall.product.api.dto.request.*;
import com.juny.mall.product.api.dto.response.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.config.annotation.Method;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductApiClient {

    @DubboReference(version = "1.0.0", timeout = 3000, retries = 0,
            cluster = "failfast", check = false,
            methods = {
                    // 图片字节（上限 5MB）经 Dubbo+Hessian2 传输，单独放宽到 10s；写操作不重试
                    @Method(name = "uploadProductImage", timeout = 10000, retries = 0),
                    // 预签名只在 product 侧本地计算，读语义允许一次重试
                    @Method(name = "presignProductImage", timeout = 5000, retries = 1)
            })
    private ProductApi productApi;

    private final CurrentUserResolver currentUserResolver;

    public ProductDetailResponse createProduct(CreateProductRequest request) {
        return invokeWithContext("createProduct",
                () -> productApi.createProduct(request));
    }

    public ProductDetailResponse updateProduct(UpdateProductRequest request) {
        return invokeWithContext("updateProduct",
                () -> productApi.updateProduct(request));
    }

    public void deleteProduct(DeleteProductRequest request) {
        invokeWithContext("deleteProduct", () -> {
            productApi.deleteProduct(request);
            return null;
        });
    }

    public ProductDetailResponse publishProduct(PublishProductRequest request) {
        return invokeWithContext("publishProduct",
                () -> productApi.publishProduct(request));
    }

    public ProductDetailResponse offShelfProduct(OffShelfProductRequest request) {
        return invokeWithContext("offShelfProduct",
                () -> productApi.offShelfProduct(request));
    }

    public ProductDetailResponse getProduct(GetProductRequest request) {
        return invokeWithContext("getProduct",
                () -> productApi.getProduct(request));
    }

    public ProductPageResponse listProducts(ListProductRequest request) {
        return invokeWithContext("listProducts",
                () -> productApi.listProducts(request));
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

            // Dubbo 3.x: 消费端从 ServerContext 读取 Provider 回传的 attachment
            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (remoteCode != null) {
                // 透传下游业务错误码, 由全局异常处理器映射
                throw new BizException(new RemoteErrorCode(remoteCode,
                        e.getMessage() == null ? "下游业务处理失败" : e.getMessage()));
            }

            if (e.isTimeout()) {
                throw new SystemException(BffErrorCode.RPC_TIMEOUT, e);
            }
            throw new SystemException(BffErrorCode.RPC_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("product-service {} unexpected error", operation, e);
            throw new SystemException(BffErrorCode.DOWNSTREAM_BIZ_ERROR);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    // ProductApiClient 中追加
    public ListAdminSkusResponse listAdminSkus(Long productId) {
        return invokeWithContext("listAdminSkus",
                () -> productApi.listAdminSkus(new ListAdminSkusRequest(productId)));
    }

    public BatchUpdatePriceResponse batchUpdatePrice(
            Long productId,
            List<BatchUpdatePriceRequest.PriceUpdateItem> items) {
        return invokeWithContext("batchUpdatePrice",
                () -> productApi.batchUpdatePrice(
                        new BatchUpdatePriceRequest(productId, items)));
    }

    public UploadProductImageResponse uploadProductImage(
            UploadProductImageRequest request) {
        return invokeWithContext("uploadProductImage",
                () -> productApi.uploadProductImage(request));
    }

    public PresignUploadResponse presignProductImage(
            PresignUploadRequest request) {
        return invokeWithContext("presignProductImage",
                () -> productApi.presignProductImage(request));
    }

    /**
     * 将下游的 String 错误码包装为 ErrorCode，供 BizException 使用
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
