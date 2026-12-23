package com.juny.mall.inventory.provider.application.facade;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.inventory.api.InventoryApi;
import com.juny.mall.inventory.api.dto.request.*;
import com.juny.mall.inventory.api.dto.response.*;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import com.juny.mall.inventory.provider.application.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.slf4j.MDC;

import java.util.function.Supplier;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@DubboService(version = "1.0.0")
@RequiredArgsConstructor
public class InventoryApiFacade implements InventoryApi {

    private final InventoryInitAppService initService;
    private final InventoryLockAppService lockService;
    private final InventoryReleaseAppService releaseService;
    private final InventoryConfirmAppService confirmService;
    private final InventoryQueryAppService queryService;
    private final InventoryBatchAppService batchService;

    @Override
    public void initializeStock(InitializeStockRequest request) {
        requireRequest(request, "initializeStock");
        execute("initializeStock", request.skuId(),
                () -> {
                    initService.initialize(request);
                    return null;
                });
    }

    @Override
    public StockOperationResponse lockStock(LockStockRequest request) {
        requireRequest(request, "lockStock");
        return execute("lockStock", request.skuId(),
                () -> lockService.lock(request));
    }

    @Override
    public StockOperationResponse releaseStock(ReleaseStockRequest request) {
        requireRequest(request, "releaseStock");
        return execute("releaseStock", request.skuId(),
                () -> releaseService.release(request));
    }

    @Override
    public StockOperationResponse confirmStock(ConfirmStockRequest request) {
        requireRequest(request, "confirmStock");
        return execute("confirmStock", request.skuId(),
                () -> confirmService.confirm(request));
    }

    @Override
    public InventorySnapshotResponse getSnapshot(GetSnapshotRequest request) {
        requireRequest(request, "getSnapshot");
        return execute("getSnapshot", request.skuId(),
                () -> queryService.getSnapshot(request));
    }

    @Override
    public BatchGetInventorySnapshotResponse batchGetSnapshot(
            BatchGetInventorySnapshotRequest request) {
        requireRequest(request, "batchGetSnapshot");
        return execute("batchGetSnapshot", request.skuIds().size(),
                () -> batchService.batchGetSnapshot(request));
    }

    @Override
    public BatchUpdateInventoryResponse batchUpdateInventory(
            BatchUpdateInventoryRequest request) {
        requireRequest(request, "batchUpdateInventory");
        return execute("batchUpdateInventory", request.items().size(),
                () -> batchService.batchUpdateInventory(request));
    }

    @Override
    public InventoryFlowPageResponse getFlowPage(GetFlowPageRequest request) {
        requireRequest(request, "getFlowPage");
        return execute("getFlowPage", request.skuId(),
                () -> queryService.getFlowPage(request));
    }

    private void requireRequest(Object request, String operation) {
        if (request == null) {
            log.warn("null request in {}", operation);
            throw new BizException(InventoryErrorCode.INVENTORY_PARAM_INVALID);
        }
    }

    private <T> T execute(String operation, Object bizKey, Supplier<T> action) {
        try {
            return action.get();
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("inventory {} unexpected error, bizKey={}, traceId={}",
                    operation, bizKey, MDC.get(AuthConstants.MDC_TRACE_ID));
            throw new SystemException(InventoryErrorCode.INVENTORY_DB_ERROR, e);
        }
    }
}
