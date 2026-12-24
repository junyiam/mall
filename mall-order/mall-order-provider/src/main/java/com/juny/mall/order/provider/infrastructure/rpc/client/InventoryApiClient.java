package com.juny.mall.order.provider.infrastructure.rpc.client;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.inventory.api.InventoryApi;
import com.juny.mall.inventory.api.dto.request.ConfirmStockRequest;
import com.juny.mall.inventory.api.dto.request.LockStockRequest;
import com.juny.mall.inventory.api.dto.request.ReleaseStockRequest;
import com.juny.mall.order.provider.application.port.InventoryPort;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * 库存中心客户端实现 InventoryPort，同时承担防腐层翻译。
 * 下游错误码不直接透传到订单错误码：库存不足映射为 INVEOTRY_LOCK_FAILED。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryApiClient implements InventoryPort {

    /**
     * 库存中心库存不足错误码
     */
    private static final String INVENTORY_INSUFFICIENT = "207002";
    /**
     * 库存中心锁定库存不足错误码 207003
     */
    private static final String LOCK_INSUFFICIENT = "207003";

    @DubboReference(version = "1.0.0", timeout = 3000, retries = 0,
            cluster = "failfast", check = false)
    private InventoryApi inventoryApi;

    @Override
    public void lockStock(Long skuId, int quantity, Long orderId) {
        try {
            invoke("lockStock", () -> inventoryApi.lockStock(
                    new LockStockRequest(skuId, quantity, orderId, 0L)
            ));
        } catch (InventorySufficientException e) {
            log.error("lock stock failed, skuId={}, orderId={}",
                    skuId, orderId);
            throw new BizException(OrderErrorCode.INVENTORY_LOCK_FAILED);
        }
    }

    @Override
    public void releaseStock(Long skuId, int quantity, Long orderId) {
        try {
            invoke("releaseStock", () -> inventoryApi.releaseStock(
                    new ReleaseStockRequest(skuId, quantity, orderId, 0L)));
        } catch (InventorySufficientException e) {
            log.error("release stock failed, lock insufficient, skuId={}, orderId={}",
                    skuId, orderId);
            // 释放时锁定库存不足属于异常：订单锁定时应有足量锁定
            throw new SystemException(OrderErrorCode.ORDER_DB_ERROR, e);
        }
    }

    @Override
    public void confirmStock(Long skuId, int quantity, Long orderId) {
        try {
            invoke("confirmStock", () -> inventoryApi.confirmStock(
                    new ConfirmStockRequest(skuId, quantity, orderId, 0L)));
        } catch (InventorySufficientException e) {
            log.error("confirm stock failed, lock insufficient, skuId={}, orderId={}",
                    skuId, orderId);
        }
    }

    private <T> T invoke(String operation, Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (RpcException e) {
            log.error("inventory {} failed, traceId={}", operation,
                    MDC.get(AuthConstants.MDC_OPERATOR_ID), e);
            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (INVENTORY_INSUFFICIENT.equals(remoteCode)
                    || LOCK_INSUFFICIENT.equals(remoteCode)) {
                throw new InventorySufficientException(remoteCode);
            }
            if (e.isTimeout()) {
                throw new SystemException(OrderErrorCode.INVENTORY_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(OrderErrorCode.INVENTORY_SERVICE_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("inventory {} unexpected error", operation, e);
            throw new SystemException(OrderErrorCode.INVENTORY_SERVICE_UNAVAILABLE);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    /**
     * 内部信号异常：库存不足，不直接暴露给应用层
     */
    private static class InventorySufficientException extends RuntimeException {
        InventorySufficientException(String code) {
            super(code);
        }
    }
}
