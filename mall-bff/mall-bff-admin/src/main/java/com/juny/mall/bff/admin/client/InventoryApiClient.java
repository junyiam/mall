package com.juny.mall.bff.admin.client;


import com.juny.mall.bff.admin.exception.BffErrorCode;
import com.juny.mall.bff.admin.security.CurrentUserResolver;
import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.inventory.api.InventoryApi;
import com.juny.mall.inventory.api.dto.request.BatchGetInventorySnapshotRequest;
import com.juny.mall.inventory.api.dto.request.BatchUpdateInventoryRequest;
import com.juny.mall.inventory.api.dto.request.BatchUpdateInventoryRequest.InventoryUpdateItem;
import com.juny.mall.inventory.api.dto.request.GetSnapshotRequest;
import com.juny.mall.inventory.api.dto.request.InitializeStockRequest;
import com.juny.mall.inventory.api.dto.response.BatchGetInventorySnapshotResponse;
import com.juny.mall.inventory.api.dto.response.BatchUpdateInventoryResponse;
import com.juny.mall.inventory.api.dto.response.InventorySnapshotResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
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
 * 库存中心 Dubbo 客户端。
 * <p>
 * 商品服务调用库存中心只做两件事：
 * <ul>
 *     <li>初始化库存：商品创建 SKU 后调用</li>
 *     <li>查询快照: 商品详情而展示可用库存</li>
 * </ul>
 * 锁定、释放、确认由订单服务调用，商品服务不涉及。
 * <p>
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryApiClient {

    @DubboReference(version = "1.0.0", timeout = 2000, retries = 0,
            cluster = "failfast", check = false)
    private InventoryApi inventoryApi;

    private final CurrentUserResolver currentUserResolver;

    /**
     * 初始化 SKU 库存。
     * 同一 skuId + warehouseId 已存在时幂等返回，不重置库存。
     *
     * @param skuId           SKU ID
     * @param initializeStock 初始可售库存
     * @param warehouseId     仓库ID, 0 表示默认仓
     */
    public void initializeStock(Long skuId, int initializeStock, Long warehouseId) {
        try {
            inventoryApi.initializeStock(new InitializeStockRequest(
                    skuId, initializeStock, warehouseId));
        } catch (RpcException e) {
            log.error("inventory initializeStock failed, skuId={}, warehouseId={}, traceId={}",
                    skuId, warehouseId, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            if (e.isTimeout()) {
                throw new SystemException(ProductErrorCode.INVENTORY_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(ProductErrorCode.INVENTORY_SERVICE_UNAVAILABLE, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    public InventorySnapshotResponse getSnapshot(Long skuId, Long warehouseId) {
        try {
            return inventoryApi.getSnapshot(
                    new GetSnapshotRequest(skuId, warehouseId));
        } catch (RpcException e) {
            log.warn("inventory getSnapshot failed, skuId={}, traceId={}",
                    skuId, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            // 快照查询失败降级返回 0, 不影响商品详情展示
            return new InventorySnapshotResponse(skuId, warehouseId == null ? 0L : warehouseId, 0, 0, 0);

        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    public BatchGetInventorySnapshotResponse batchGetSnapshot(List<Long> skuIds, Long warehouseId) {
        return invokeWithContext("batchGetSnapshot",
                () -> inventoryApi.batchGetSnapshot(
                        new BatchGetInventorySnapshotRequest(skuIds, warehouseId)));
    }

    public BatchUpdateInventoryResponse batchUpdateInventory(
            List<InventoryUpdateItem> items,
            String batchIdempotencyKey, String reason) {
        BatchUpdateInventoryRequest request = new BatchUpdateInventoryRequest(
                items, batchIdempotencyKey,reason, currentUserResolver.getUserId());
        return invokeWithContext("batchUpdateInventory",
                () -> inventoryApi.batchUpdateInventory(request));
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
            log.error("inventory-service {} failed, traceId={}", operation,
                    MDC.get(AuthConstants.MDC_TRACE_ID), e);

            // Dubbo 3.x: 消费端从 ServerContext 读取 Provider 回传的 attachment
            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (remoteCode != null) {
                // 透传下游业务错误码, 由全局异常处理器映射
                throw new BizException(new InventoryApiClient.RemoteErrorCode(remoteCode,
                        e.getMessage() == null ? "下游业务处理失败" : e.getMessage()));
            }

            if (e.isTimeout()) {
                throw new SystemException(BffErrorCode.RPC_TIMEOUT, e);
            }
            throw new SystemException(BffErrorCode.RPC_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("inventory-service {} unexpected error", operation, e);
            throw new SystemException(BffErrorCode.DOWNSTREAM_BIZ_ERROR);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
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
